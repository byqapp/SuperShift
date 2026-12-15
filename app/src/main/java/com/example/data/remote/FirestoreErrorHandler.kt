package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType(val wireName: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

data class FirestoreErrorInfo(
  val error: String,
  val operationType: String,
  val path: String?,
  val authInfo: Map<String, Any?>,
) {
  fun toJsonString(): String =
    JSONObject().apply {
      put("error", error)
      put("operationType", operationType)
      put("path", path ?: JSONObject.NULL)
      put(
        "authInfo",
        JSONObject().apply {
          authInfo.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) }
        },
      )
    }.toString()
}

object FirestoreErrorHandler {
  private const val TAG = "FirestoreError"

  fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth,
    rethrow: Boolean = false,
  ): Exception {
    val currentUser = auth.currentUser
    val providerList =
      currentUser?.providerData?.map { info ->
        mapOf(
          "providerId" to info.providerId,
          "displayName" to info.displayName,
          "email" to info.email,
          "photoUrl" to info.photoUrl?.toString(),
        )
      }.orEmpty()

    val info =
      FirestoreErrorInfo(
        error = error.message ?: error.toString(),
        operationType = operationType.wireName,
        path = path,
        authInfo =
          mapOf(
            "userId" to currentUser?.uid,
            "email" to currentUser?.email,
            "emailVerified" to currentUser?.isEmailVerified,
            "isAnonymous" to currentUser?.isAnonymous,
            "providerInfo" to providerList,
          ),
      )

    val jsonMsg = info.toJsonString()
    Log.e(TAG, "Firestore Error: $jsonMsg", error)

    val mapped =
      if (error is FirebaseFirestoreException &&
        error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
      ) {
        SecurityException("Akses Firestore ditolak pada $path (${operationType.wireName}).")
      } else if (error is Exception) {
        error
      } else {
        IllegalStateException(jsonMsg, error)
      }

    if (rethrow) {
      throw mapped
    }
    return mapped
  }
}
