package com.moexmonitor.app.data.api.gigachat

class GigaChatHttpException(
    val statusCode: Int,
    message: String,
) : RuntimeException(message)

