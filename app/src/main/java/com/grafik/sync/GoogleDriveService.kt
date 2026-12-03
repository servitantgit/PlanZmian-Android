@file:Suppress("DEPRECATION")
package com.grafik.sync

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.api.services.drive.model.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GoogleDriveService(private val context: Context) {

    companion object {
        private const val TAG = "GoogleDriveSync"
        private const val FILENAME = "grafik_backup.json"
    }

    fun getSignInIntent(): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_FILE), Scope(DriveScopes.DRIVE_APPDATA))
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    private fun getDriveService(account: GoogleSignInAccount): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(
            context, listOf(DriveScopes.DRIVE_FILE, DriveScopes.DRIVE_APPDATA)
        )
        credential.selectedAccount = account.account
        return Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            credential
        ).setApplicationName("Grafik").build()
    }

    suspend fun backup(json: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val account = GoogleSignIn.getLastSignedInAccount(context) 
                ?: throw Exception("No account signed in")
            val drive = getDriveService(account)

            val metadata = File().apply {
                name = FILENAME
                parents = listOf("appDataFolder")
            }
            val content = ByteArrayContent.fromString("application/json", json)

            val files = drive.files().list()
                .setSpaces("appDataFolder")
                .setQ("name = '$FILENAME'")
                .execute()

            val existingFile = files.files.firstOrNull()
            if (existingFile != null) {
                drive.files().update(existingFile.id, null, content).execute()
                Log.d(TAG, "Backup updated: ${existingFile.id}")
            } else {
                val newFile = drive.files().create(metadata, content).execute()
                Log.d(TAG, "Backup created: ${newFile.id}")
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Backup error", e)
            false
        }
    }

    suspend fun restore(): String? = withContext(Dispatchers.IO) {
        try {
            val account = GoogleSignIn.getLastSignedInAccount(context) 
                ?: throw Exception("No account signed in")
            val drive = getDriveService(account)

            val files = drive.files().list()
                .setSpaces("appDataFolder")
                .setQ("name = '$FILENAME'")
                .execute()

            val existingFile = files.files.firstOrNull() ?: return@withContext null
            val out = java.io.ByteArrayOutputStream()
            drive.files().get(existingFile.id).executeMediaAndDownloadTo(out)
            Log.d(TAG, "Restore successful")
            out.toString("UTF-8")
        } catch (e: Exception) {
            Log.e(TAG, "Restore error", e)
            null
        }
    }
}
