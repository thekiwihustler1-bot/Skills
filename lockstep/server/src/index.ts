import { createServer } from './http.js';

const port = Number(process.env.PORT ?? 8787);
const { server, tick, close } = createServer({ trustProxy: process.env.TRUST_PROXY === '1' });

const timer = setInterval(tick, 30_000);

server.listen(port, () => {
  console.log(`Lockstep server listening on http://localhost:${port}`);
});

for (const signal of ['SIGINT', 'SIGTERM'] as const) {
  process.on(signal, () => {
    clearInterval(timer);
    close().then(() => process.exit(0));
  });
}
