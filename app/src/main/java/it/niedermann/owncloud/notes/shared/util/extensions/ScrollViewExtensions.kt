/*
 * Nextcloud Notes - Android Client
 *
 * SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
@file:JvmName("ScrollViewExtensions")

package it.niedermann.owncloud.notes.shared.util.extensions

import android.widget.ScrollView
import androidx.core.view.doOnNextLayout

/**
 * Scrolls to [targetScrollY]. A [ScrollView] can not scroll further than its content is high, so while the
 * content is not laid out yet, the target is applied again once the content has been laid out.
 */
fun ScrollView.restoreScrollY(targetScrollY: Int) {
    post {
        scrollY = targetScrollY
        val reachedScrollY = scrollY
        if (reachedScrollY == targetScrollY) {
            return@post
        }
        getChildAt(0)?.doOnNextLayout {
            if (scrollY == reachedScrollY) {
                scrollY = targetScrollY
            }
        }
    }
}
