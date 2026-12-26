/*
 * Copyright (C) 2026 Muhammad Tayyab Akram
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.mta.tehreer.widget

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import com.mta.tehreer.layout.ComposedFrame
import com.mta.tehreer.layout.ViewAttachment
import java.util.IdentityHashMap
import kotlin.math.roundToInt

/** The place that the view of a [ViewAttachment] takes in the current frame, in container coordinates. */
internal class ViewSlot(val attachment: ViewAttachment, val rect: Rect)

internal fun TextContainer.resolveViewSlots(frame: ComposedFrame): List<ViewSlot> {
    val source = frameSpanned ?: return emptyList()
    val slots = mutableListOf<ViewSlot>()

    for (attachment in source.getSpans(frame.startIndex, frame.endIndex, ViewAttachment::class.java)) {
        val start = source.getSpanStart(attachment)
        if (start < frame.startIndex || start >= frame.endIndex) {
            continue
        }

        val line = frame.lines[frame.getLineIndexForChar(start)]
        val run = line.runs.firstOrNull { start >= it.startIndex && start < it.endIndex } ?: continue
        val rect = computeViewRect(frame, line, run, attachment)

        slots.add(
            ViewSlot(
                attachment,
                Rect(rect.left.roundToInt(), rect.top.roundToInt(), rect.right.roundToInt(), rect.bottom.roundToInt())
            )
        )
    }

    slots.sortBy { it.rect.top }

    return slots
}

internal fun TextContainer.detachOrphanViews() {
    val liveAttachments = IdentityHashMap<ViewAttachment, Boolean>()
    for (slot in viewSlots) {
        liveAttachments[slot.attachment] = true
    }

    for ((attachment, view) in attachmentViews.entries.toList()) {
        if (!liveAttachments.containsKey(attachment)) {
            detachView(attachment, view)
        }
    }

    measuredViews.keys.retainAll { liveAttachments.containsKey(it) }
    resizingViews.keys.retainAll { liveAttachments.containsKey(it) }
}

private fun TextContainer.detachView(attachment: ViewAttachment, view: View) {
    attachmentViews.remove(attachment)
    forgetView(attachment, view)
    removeView(view)
}

/** The same text can be in another container by now, whose view is left alone. */
private fun forgetView(attachment: ViewAttachment, view: View) {
    if (attachment.view === view) {
        attachment.view = null
    }
}

/**
 * Lets the attachments go of the views, which this container keeps in case it comes back. The text
 * can live much longer than the container, and would keep the views and their activity with it.
 */
internal fun TextContainer.forgetAttachmentViews() {
    for ((attachment, view) in attachmentViews) {
        forgetView(attachment, view)
    }
}

internal fun TextContainer.restoreAttachmentViews() {
    for ((attachment, view) in attachmentViews) {
        attachment.view = view
    }
}

/**
 * Whether a view at [rect] is on the screen, or no further from it than
 * [TextContainer.viewAttachmentPrefetchDistance]. A view with no room yet counts too when it is at the
 * place of the screen, or it would never be attached and never grow.
 */
private fun TextContainer.isNearScreen(rect: Rect): Boolean {
    val margin = viewAttachmentPrefetchDistance
    val top = visibleRect.top - margin
    val bottom = visibleRect.bottom + margin

    if (!rect.isEmpty) {
        return rect.left < visibleRect.right && rect.right > visibleRect.left &&
            rect.top < bottom && rect.bottom > top
    }

    return rect.left <= visibleRect.right && rect.right >= visibleRect.left &&
        rect.top <= bottom && rect.bottom >= top
}

internal fun TextContainer.layoutViews() {
    for (slot in viewSlots) {
        val attachment = slot.attachment
        val rect = slot.rect
        var view = attachmentViews[attachment]

        if (!attachment.retainWhenOffscreen && !isNearScreen(rect)) {
            if (view != null) {
                detachView(attachment, view)
            }

            continue
        }

        if (view == null) {
            view = measuredViews.remove(attachment) ?: attachment.createView(context)

            attachmentViews[attachment] = view
            if (!hasLeftWindow) {
                attachment.view = view
            }

            addView(view, ViewGroup.LayoutParams(rect.width(), rect.height()))
        }

        view.measure(
            View.MeasureSpec.makeMeasureSpec(rect.width(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(rect.height(), View.MeasureSpec.EXACTLY)
        )
        view.layout(rect.left, rect.top, rect.right, rect.bottom)

        if (isFrameFresh && resizingViews.remove(attachment) != null) {
            view.visibility = View.VISIBLE
        }
    }

    isFrameFresh = false
}

/**
 * Measures the views of the attachments that leave their height to the view, at the width that the text
 * has, and hands the heights to the attachments, which the frame reads.
 */
internal fun TextContainer.measureAttachments() {
    val source = frameSpanned ?: return

    for (attachment in source.getSpans(0, source.length, ViewAttachment::class.java)) {
        attachment.attachTo(this)

        if (attachment.isMeasured) {
            measureAttachment(attachment)
        }
    }
}

internal fun TextContainer.measureAttachment(attachment: ViewAttachment): Boolean {
    val view = attachmentViews[attachment] ?: measuredViews.getOrPut(attachment) { attachment.createView(context) }

    val height = attachment.onMeasure(properties.layoutWidth, view).height.coerceAtLeast(0)
    val isChanged = attachment.measuredHeight != height

    attachment.measuredHeight = height

    return isChanged
}

internal fun forceLayoutTree(view: View) {
    view.forceLayout()

    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            forceLayoutTree(view.getChildAt(i))
        }
    }
}
