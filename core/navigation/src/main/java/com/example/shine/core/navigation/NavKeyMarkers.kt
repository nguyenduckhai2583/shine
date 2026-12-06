package com.example.shine.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Navigation keys only accessible when unauthenticated.
 */
interface UnauthenticatedNavKey : NavKey

/**
 * Navigation keys only accessible during workspace selection.
 */
interface SelectWorkspaceNavKey : NavKey

/**
 * Navigation keys only accessible within an authenticated workspace session.
 */
interface AuthenticatedNavKey : NavKey
