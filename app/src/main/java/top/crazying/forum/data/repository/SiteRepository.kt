package top.crazying.forum.data.repository

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.BugReportDetailResponse
import top.crazying.forum.data.remote.dto.BugReportListResponse
import top.crazying.forum.data.remote.dto.BugReportStatsResponse
import top.crazying.forum.data.remote.dto.ChangelogDetailResponse
import top.crazying.forum.data.remote.dto.ChangelogListResponse
import top.crazying.forum.data.remote.dto.CreateSubmissionRequest
import top.crazying.forum.data.remote.dto.CreateSubmissionResponse
import top.crazying.forum.data.remote.dto.DailyQuoteResponse
import top.crazying.forum.data.remote.dto.GuideDetailResponse
import top.crazying.forum.data.remote.dto.GuidesResponse
import top.crazying.forum.data.remote.dto.MediaUploadResponse
import top.crazying.forum.data.remote.dto.NewspaperSubmissionDetailResponse
import top.crazying.forum.data.remote.dto.NewspaperSubmissionListResponse
import top.crazying.forum.data.remote.dto.ReportBugRequest
import top.crazying.forum.data.remote.dto.SiteConfigResponse
import java.io.File

class SiteRepository(private val api: ForumApi) {

    suspend fun siteConfig(): SiteConfigResponse {
        val response = apiCall { api.siteConfig() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun dailyQuote(): DailyQuoteResponse {
        val response = apiCall { api.dailyQuote() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guides(): GuidesResponse {
        val response = apiCall { api.guides() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guideDetail(id: String): GuideDetailResponse {
        val response = apiCall { api.guideDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun changelogs(page: Int = 1): ChangelogListResponse {
        val response = apiCall { api.changelogs(page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun changelogDetail(id: Long): ChangelogDetailResponse {
        val response = apiCall { api.changelogDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun bugReports(status: Int? = null, page: Int = 1): BugReportListResponse {
        val response = apiCall { api.bugReports(status, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun bugReportStats(): BugReportStatsResponse {
        val response = apiCall { api.bugReportStats() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun bugReportDetail(id: Long): BugReportDetailResponse {
        val response = apiCall { api.bugReportDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun reportBug(request: ReportBugRequest) {
        val response = apiCall { api.reportBug(request) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun mySubmissions(page: Int = 1): NewspaperSubmissionListResponse {
        val response = apiCall { api.mySubmissions(page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun mySubmission(id: Long): NewspaperSubmissionDetailResponse {
        val response = apiCall { api.mySubmission(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun createSubmission(request: CreateSubmissionRequest): CreateSubmissionResponse {
        val response = apiCall { api.createSubmission(request) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun updateSubmission(id: Long, request: CreateSubmissionRequest) {
        val response = apiCall { api.updateSubmission(id, request) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun withdrawSubmission(id: Long) {
        val response = apiCall { api.withdrawSubmission(id) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun uploadMedia(file: File, mimeType: String, scene: String = "post_image"): MediaUploadResponse {
        val body = file.asRequestBody(mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("file", file.name, body)
        val sceneBody = scene.toRequestBody("text/plain".toMediaType())
        val response = apiCall { api.uploadMedia(part, sceneBody) }
        requireSuccess(response.success, response.message)
        return response
    }
}
