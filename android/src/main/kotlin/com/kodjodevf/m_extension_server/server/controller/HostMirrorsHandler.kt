package com.kodjodevf.m_extension_server.server.controller

import com.fasterxml.jackson.databind.ObjectMapper
import eu.kanade.tachiyomi.network.HostMirrors
import fi.iki.elonen.NanoHTTPD

/**
 * Applies the mirror set the host app pushes through /setHostMirrors, so
 * extension fetches follow the user's mirrors of a source's domain.
 */
class HostMirrorsHandler {
    private val objectMapper = ObjectMapper()

    fun serve(session: NanoHTTPD.IHTTPSession): NanoHTTPD.Response {
        return try {
            val body = mutableMapOf<String, String>()
            session.parseBody(body)
            val json = body["postData"] ?: throw IllegalArgumentException("No JSON body")
            val root = objectMapper.readTree(json)
            val mirrors = mutableMapOf<String, String>()
            root.get("mirrors")?.fields()?.forEach { field ->
                mirrors[field.key] = field.value.asText()
            }
            HostMirrors.set(mirrors)
            NanoHTTPD.newFixedLengthResponse(
                NanoHTTPD.Response.Status.OK,
                "application/json",
                """{"ok":true,"count":${mirrors.size}}""",
            )
        } catch (e: Exception) {
            NanoHTTPD.newFixedLengthResponse(
                NanoHTTPD.Response.Status.BAD_REQUEST,
                "application/json",
                """{"ok":false,"error":"${e.message ?: "invalid body"}"}""",
            )
        }
    }
}
