package com.shieldteq.bhumi.data

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

object LandApi {
    private const val LAND_URL = "https://harita.shieldteq.com/bhumi/land"

    fun fetchLands(): List<Land> {
        val connection = (URL(LAND_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }

        try {
            val status = connection.responseCode
            val body = (if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            })?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                error("Sync failed ($status)")
            }

            return parseLands(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseLands(body: String): List<Land> {
        val root = JSONArray(body)
        return buildList {
            for (index in 0 until root.length()) {
                val landJson = root.getJSONObject(index)
                val coordinatesJson = landJson.getJSONArray("coordinates")
                val coordinates = buildList {
                    for (coordinateIndex in 0 until coordinatesJson.length()) {
                        val coordinateJson = coordinatesJson.getJSONObject(coordinateIndex)
                        add(
                            GeoCoordinate(
                                latitude = coordinateJson.getDouble("latitude"),
                                longitude = coordinateJson.getDouble("longitude")
                            )
                        )
                    }
                }
                if (coordinates.size < 3) continue
                add(
                    Land(
                        id = landJson.getString("id"),
                        name = landJson.getString("name"),
                        coordinates = coordinates
                    )
                )
            }
        }
    }
}
