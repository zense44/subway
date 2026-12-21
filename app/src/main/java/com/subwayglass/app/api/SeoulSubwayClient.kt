package com.subwayglass.app.api

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 서울 열린데이터광장 실시간 지하철 도착 정보 HTTP 클라이언트.
 *
 * GET {base}/api/subway/{API_KEY}/json/realtimeStationArrival/0/20/{stationName}
 * API 키는 사용자가 설정 화면에서 입력해 SharedPreferences 에만 저장하며 코드에 하드코딩하지 않는다.
 * HTTPS 를 먼저 시도하고 연결 계열 오류면 HTTP 로 한 번 더 시도한다 (서버가 HTTP 만 받는 경우 대비).
 */
class SeoulSubwayClient(
    private val connectTimeoutMs: Int = 6000,
    private val readTimeoutMs: Int = 6000,
) {

    fun fetchArrivals(apiKey: String, stationName: String): SeoulParseResult {
        val key = apiKey.trim()
        if (key.isEmpty()) return SeoulParseResult.Error("서울시 API 키가 없어요")
        val station = stationName.trim()
        if (station.isEmpty()) return SeoulParseResult.Error("역 이름을 입력해 주세요")
        val encodedStation = runCatching { URLEncoder.encode(station, "UTF-8") }.getOrElse { station }
        val path = "swopenapi.seoul.go.kr/api/subway/$key/json/realtimeStationArrival/0/20/$encodedStation"

        val httpsResult = request("https://$path")
        if (httpsResult is SeoulParseResult.Error && httpsResult.message.startsWith(NETWORK_ERROR_PREFIX)) {
            val httpResult = request("http://$path")
            if (httpResult is SeoulParseResult.Error && httpResult.message.startsWith(NETWORK_ERROR_PREFIX)) {
                return httpResult
            }
            return httpResult
        }
        return httpsResult
    }

    private fun request(urlText: String): SeoulParseResult {
        var connection: HttpURLConnection? = null
        return try {
            val conn = (URL(urlText).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
            }
            connection = conn
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (body.isBlank()) {
                SeoulParseResult.Error("${NETWORK_ERROR_PREFIX}: 서버 응답이 비어 있어요 (HTTP $code)")
            } else {
                SeoulArrivalParser.parse(body)
            }
        } catch (e: IOException) {
            SeoulParseResult.Error("${NETWORK_ERROR_PREFIX}: ${e.message ?: e.javaClass.simpleName}")
        } catch (e: SecurityException) {
            SeoulParseResult.Error("${NETWORK_ERROR_PREFIX}: ${e.message ?: "네트워크 권한 없음"}")
        } catch (e: Exception) {
            SeoulParseResult.Error("${NETWORK_ERROR_PREFIX}: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    companion object {
        const val NETWORK_ERROR_PREFIX = "네트워크 오류"
    }
}
