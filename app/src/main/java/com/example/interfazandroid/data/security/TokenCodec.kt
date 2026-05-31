package com.example.interfazandroid.data.security

interface TokenCodec {
    fun encode(value: String): String
    fun decode(value: String): String
}

object PlainTokenCodec : TokenCodec {
    override fun encode(value: String): String = value
    override fun decode(value: String): String = value
}
