package com.example.stationinspector.data.remote

import com.example.stationinspector.data.remote.dto.DirectionsRequest
import com.example.stationinspector.data.remote.dto.JobDto
import com.example.stationinspector.data.remote.dto.OptimizationRequest
import com.example.stationinspector.data.remote.dto.VehicleDto
import com.example.stationinspector.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Guards the ORS endpoint URLs. api.openrouteservice.org was shut down on
 * 2026-11-24 (410 Gone), which silently broke the Optimize button; every
 * service now lives under api.heigit.org with its own prefix. No network:
 * an interceptor records the request and returns a canned body.
 */
class OrsApiServiceUrlTest {

    private val requests = mutableListOf<Request>()
    private var cannedBody = "{}"
    private lateinit var api: OrsApiService

    @Before
    fun setUp() {
        val recorder = Interceptor { chain ->
            requests += chain.request()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(cannedBody.toResponseBody("application/json".toMediaType()))
                .build()
        }
        api = Retrofit.Builder()
            .baseUrl(NetworkModule.BASE_URL)
            .client(OkHttpClient.Builder().addInterceptor(recorder).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OrsApiService::class.java)
    }

    @Test
    fun `optimization posts to HeiGIT vroom endpoint`() = runTest {
        cannedBody = """{"code":0,"unassigned":[],"routes":[]}"""
        api.getOptimization(
            OptimizationRequest(
                jobs = listOf(JobDto(id = 1, location = listOf(13.5, 50.0))),
                vehicles = listOf(VehicleDto(id = 1, start = listOf(14.0, 49.9)))
            )
        )
        assertEquals("POST", requests.single().method)
        assertEquals("https://api.heigit.org/vroom/v0", requests.single().url.toString())
    }

    @Test
    fun `directions posts to HeiGIT openrouteservice endpoint`() = runTest {
        cannedBody = """{"routes":[]}"""
        api.getDirections(DirectionsRequest(listOf(listOf(14.0, 49.9), listOf(13.5, 50.0))))
        assertEquals(
            "https://api.heigit.org/openrouteservice/v2/directions/driving-car",
            requests.single().url.toString()
        )
    }

    @Test
    fun `geocode searches HeiGIT pelias endpoint`() = runTest {
        cannedBody = """{"features":[]}"""
        api.searchGeocode("Beroun")
        val url = requests.single().url
        assertEquals("api.heigit.org", url.host)
        assertEquals("/pelias/v1/search", url.encodedPath)
        assertEquals("Beroun", url.queryParameter("text"))
    }
}
