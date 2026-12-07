import Foundation

struct LockstepError: LocalizedError {
    let code: String
    let message: String
    let status: Int
    var errorDescription: String? { message }
}

/// Talks to the Lockstep server (server/src/http.ts).
final class LockstepAPI {
    let baseURL: URL
    private let urlSession: URLSession
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    init(baseURL: URL, urlSession: URLSession = .shared) {
        self.baseURL = baseURL
        self.urlSession = urlSession
    }

    func create(_ request: CreateRequest) async throws -> JoinedResponse {
        try await send("POST", "/sessions", body: try encoder.encode(request))
    }

    func join(code: String, you: You) async throws -> JoinedResponse {
        try await send("POST", "/sessions/join", body: try encoder.encode(JoinRequest(code: code, you: you)))
    }

    func session(_ auth: Auth) async throws -> Session {
        let response: SessionResponse = try await send("GET", "/sessions/\(auth.sessionId)", token: auth.token)
        return response.session
    }

    func recap(_ auth: Auth) async throws -> Recap {
        let response: RecapResponse = try await send("GET", "/sessions/\(auth.sessionId)/recap", token: auth.token)
        return response.recap
    }

    /// One of the session actions: apps, leave, lock, release, take-back, emergency-unlock,
    /// lock-state, blocked-open, nudge, not-yet, push-token.
    func action(_ auth: Auth, _ name: String, _ body: [String: Any] = [:]) async throws -> Session {
        let data = try JSONSerialization.data(withJSONObject: body)
        let response: SessionResponse = try await send("POST", "/sessions/\(auth.sessionId)/\(name)", body: data, token: auth.token)
        return response.session
    }

    /// Live snapshots of the session. Ends when the connection drops; the caller reconnects.
    func live(_ auth: Auth) -> AsyncThrowingStream<LiveMessage, Error> {
        var components = URLComponents(url: baseURL.appendingPathComponent("sessions/\(auth.sessionId)/live"), resolvingAgainstBaseURL: false)!
        components.scheme = baseURL.scheme == "https" ? "wss" : "ws"
        var request = URLRequest(url: components.url!)
        request.setValue("Bearer \(auth.token)", forHTTPHeaderField: "Authorization")
        let task = urlSession.webSocketTask(with: request)
        let decoder = decoder

        return AsyncThrowingStream { continuation in
            task.resume()
            let receiving = Task {
                do {
                    while !Task.isCancelled {
                        let data: Data
                        switch try await task.receive() {
                        case .string(let text): data = Data(text.utf8)
                        case .data(let bytes): data = bytes
                        @unknown default: continue
                        }
                        continuation.yield(try decoder.decode(LiveMessage.self, from: data))
                    }
                    continuation.finish()
                } catch {
                    continuation.finish(throwing: error)
                }
            }
            // Keeps proxies and load balancers from closing a quiet connection.
            let pinging = Task {
                while !Task.isCancelled {
                    try? await Task.sleep(nanoseconds: 25_000_000_000)
                    task.sendPing { _ in }
                }
            }
            continuation.onTermination = { _ in
                receiving.cancel()
                pinging.cancel()
                task.cancel(with: .goingAway, reason: nil)
            }
        }
    }

    private func send<T: Decodable>(_ method: String, _ path: String, body: Data? = nil, token: String? = nil) async throws -> T {
        var request = URLRequest(url: baseURL.appendingPathComponent(String(path.dropFirst())))
        request.httpMethod = method
        request.timeoutInterval = 15
        if let body {
            request.httpBody = body
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        }
        if let token { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }

        let (data, response) = try await urlSession.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard (200..<300).contains(status) else {
            if let error = try? decoder.decode(ErrorResponse.self, from: data) {
                throw LockstepError(code: error.error.code, message: error.error.message, status: status)
            }
            throw LockstepError(code: "http_\(status)", message: "The server answered \(status).", status: status)
        }
        return try decoder.decode(T.self, from: data)
    }
}
