package com.shieldteq.bhumi.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LandRepository(context: Context) {
    private val file = File(context.filesDir, "lands.json")

    fun load(): List<Land> {
        if (!file.exists()) return emptyList()

        return runCatching {
            val root = JSONArray(file.readText())
            buildList {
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
                    add(
                        Land(
                            id = landJson.getString("id"),
                            name = landJson.getString("name"),
                            coordinates = coordinates
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(lands: List<Land>) {
        val root = JSONArray()
        lands.forEach { land ->
            val landJson = JSONObject()
            landJson.put("id", land.id)
            landJson.put("name", land.name)
            val coordinatesJson = JSONArray()
            land.coordinates.forEach { coordinate ->
                coordinatesJson.put(
                    JSONObject()
                        .put("latitude", coordinate.latitude)
                        .put("longitude", coordinate.longitude)
                )
            }
            landJson.put("coordinates", coordinatesJson)
            root.put(landJson)
        }
        file.writeText(root.toString())
    }
}
