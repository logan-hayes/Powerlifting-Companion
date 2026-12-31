package com.example.powerlifter_companion.util

import java.util.UUID

/** A row id that is unique across devices, so rows created offline can't clash in sync. */
fun newId(): String = UUID.randomUUID().toString()

/**
 * The only user until accounts exist. Every user_id column cascades on update,
 * so signing in can change this one users row to the real account id.
 */
const val LOCAL_USER_ID = "00000000-0000-4000-8000-000000000001"
