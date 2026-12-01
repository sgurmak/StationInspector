package com.example.stationinspector.data.remote

import com.example.stationinspector.data.remote.dto.DirectionsRequest
import com.example.stationinspector.data.remote.dto.DirectionsResponse
import com.example.stationinspector.data.remote.dto.OptimizationRequest
import com.example.stationinspector.data.remote.dto.OptimizationResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import com.example.stationinspector.data.remote.dto.GeocodeResponse

/**
 * OpenRouteService endpoints on api.heigit.org (the old api.openrouteservice.org
 * host returns 410 Gone since 2026-11-24). Each service has its own prefix:
 * directions → `openrouteservice/v2`, optimization (VROOM) → `vroom/v0`,
 * geocoding (Pelias) → `pelias/v1`. Paths are relative — no leading slash —
 * so they resolve against NetworkModule.BASE_URL.
 */
interface OrsApiService {
    @POST("openrouteservice/v2/directions/driving-car")
    suspend fun getDirections(@Body request: DirectionsRequest): DirectionsResponse

    @POST("vroom/v0")
    suspend fun getOptimization(@Body request: OptimizationRequest): OptimizationResponse

    @GET("pelias/v1/search")
    suspend fun searchGeocode(@Query("text") text: String): GeocodeResponse
}
