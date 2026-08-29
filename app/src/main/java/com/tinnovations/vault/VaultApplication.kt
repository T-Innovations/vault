package com.tinnovations.vault

import android.app.Application

/**
 * No-op Application subclass — declared in the manifest only so a future
 * crash-handler / lifecycle hook has somewhere to live without touching
 * MainActivity.
 *
 * We deliberately do NOT install Firebase, analytics, or any auto-init
 * SDK here. That's the policy that backs our "no data collected" answer
 * on the Google Play Data Safety form.
 */
class VaultApplication : Application()
