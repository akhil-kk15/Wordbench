package com.personal.dictionary.ui.components

import kotlin.math.max

/**
 * Greedy 2D rectangle packer for dense horizontal + vertical typographic word clouds.
 * Places large anchor words first, then automatically fills every leftover gap with
 * medium and compact words so there are no awkward empty spaces and zero overlaps.
 */
object WordCloudPacker {

    data class BoxSize(val width: Int, val height: Int)

    data class PlacedBox(
        val index: Int,
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int,
    )

    data class PackResult(
        val placements: List<PlacedBox>,
        val totalHeight: Int,
    )

    fun pack(
        items: List<BoxSize>,
        containerWidth: Int,
        maxHeight: Int,
        gapPx: Int,
        stepPx: Int,
        seed: Int = 0,
    ): PackResult {
        if (containerWidth <= 0 || maxHeight <= 0 || items.isEmpty()) {
            return PackResult(emptyList(), 0)
        }

        val step = stepPx.coerceAtLeast(4)
        val placed = ArrayList<PlacedBox>(items.size)
        var maxBottom = 0

        // Place items in descending visual prominence while preserving index mapping
        val order = items.indices.sortedByDescending { idx ->
            val b = items[idx]
            // Prioritize larger area & taller hero words first so smaller words pack into gaps
            (b.width.toLong() * b.height.toLong()) + (max(b.width, b.height).toLong() * 24L)
        }

        for ((rank, idx) in order.withIndex()) {
            val box = items[idx]
            val w = box.width
            val h = box.height
            if (w <= 0 || h <= 0 || w > containerWidth || h > maxHeight) continue

            val maxX = containerWidth - w
            val maxY = maxHeight - h

            // Alternate scan direction (left->right, right->left, center-out) so the
            // cloud distributes evenly across the entire width rather than clustering left.
            val scanMode = (rank + seed) % 3
            var foundX = -1
            var foundY = -1

            var y = 0
            while (y <= maxY && foundX == -1) {
                when (scanMode) {
                    0 -> {
                        var x = 0
                        while (x <= maxX) {
                            if (!overlapsAny(placed, x, y, w, h, gapPx)) {
                                foundX = x
                                foundY = y
                                break
                            }
                            x += step
                        }
                    }
                    1 -> {
                        var x = maxX
                        while (x >= 0) {
                            if (!overlapsAny(placed, x, y, w, h, gapPx)) {
                                foundX = x
                                foundY = y
                                break
                            }
                            x -= step
                        }
                    }
                    else -> {
                        val center = maxX / 2
                        var offset = 0
                        while (center - offset >= 0 || center + offset <= maxX) {
                            val leftX = center - offset
                            if (leftX >= 0 && !overlapsAny(placed, leftX, y, w, h, gapPx)) {
                                foundX = leftX
                                foundY = y
                                break
                            }
                            if (offset > 0) {
                                val rightX = center + offset
                                if (rightX <= maxX && !overlapsAny(placed, rightX, y, w, h, gapPx)) {
                                    foundX = rightX
                                    foundY = y
                                    break
                                }
                            }
                            offset += step
                        }
                    }
                }
                y += step
            }

            if (foundX != -1) {
                placed.add(PlacedBox(idx, foundX, foundY, w, h))
                maxBottom = max(maxBottom, foundY + h)
            }
        }

        return PackResult(placements = placed, totalHeight = maxBottom)
    }

    private fun overlapsAny(
        placed: List<PlacedBox>,
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        gap: Int,
    ): Boolean {
        val left = x - gap
        val top = y - gap
        val right = x + w + gap
        val bottom = y + h + gap
        for (i in placed.indices) {
            val p = placed[i]
            if (left < p.x + p.width && right > p.x && top < p.y + p.height && bottom > p.y) {
                return true
            }
        }
        return false
    }
}
