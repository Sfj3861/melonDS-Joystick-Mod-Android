package me.magnum.melonds.github

import me.magnum.melonds.github.dtos.ReleaseDto
import retrofit2.http.GET

interface GitHubApi {
    @GET("/repos/Sfj3861/melonDS-Joystick-Mod-Android/releases/latest")
    suspend fun getLatestRelease(): ReleaseDto

    @GET("/repos/Sfj3861/melonDS-Joystick-Mod-Android/releases/tags/nightly-release")
    suspend fun getLatestNightlyRelease(): ReleaseDto
}