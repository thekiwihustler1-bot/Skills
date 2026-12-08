package com.example.lockstep.core

/**
 * Coat-check ticket numbers. Each person's number is the last three digits of the session code,
 * counted up in the order people joined, so everyone's phone shows the same number for the same
 * person without the server storing it. The iPhone app computes it the same way.
 */
object Tickets {
    fun number(code: String, joinIndex: Int): String {
        val base = code.takeLast(3).toIntOrNull() ?: 0
        return ((base + joinIndex) % 1000).toString().padStart(3, '0')
    }

    /** Member id to ticket number, by join time; ties keep the server's order. */
    fun numbers(session: Session): Map<String, String> =
        session.members.withIndex()
            .sortedWith(compareBy({ it.value.joinedAt }, { it.index }))
            .mapIndexed { order, (_, member) -> member.id to number(session.code, order) }
            .toMap()
}
