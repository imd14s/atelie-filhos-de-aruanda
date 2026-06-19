package com.atelie.ecommerce.infrastructure.service.shipping;

import java.util.List;
import java.util.Map;

/**
 * Utility that calculates the minimal box dimensions needed to pack items.
 * Returns dimensions as width, height, length in cm WITH +3cm padding
 * for packaging material.
 * <p>
 * This calculator does NOT enforce minimum dimensions — each driver
 * (MelhorEnvio, J3Flex) applies its own min/max business rules.
 */
public final class BoxDimensionCalculator {

    private static final int PADDING_CM = 3;

    private BoxDimensionCalculator() {
    }

    /**
     * Estimates the smallest box that fits {@code quantity} identical items
     * of the given dimensions. Tries 6 orientations and up to 10 layers
     * to find the lowest-volume arrangement.
     *
     * @param quantity number of items
     * @param width    item width in cm
     * @param height   item height in cm
     * @param length   item length in cm
     * @return int[]{ width, height, length } of the box, each +PADDING_CM
     */
    public static int[] estimateBoxDimensions(int quantity, int width, int height, int length) {
        int bestVol = Integer.MAX_VALUE;
        int bestW = 1;
        int bestH = 1;
        int bestL = 1;

        int[][] orientations = {
                { height, width, length },
                { height, length, width },
                { width, height, length },
                { width, length, height },
                { length, width, height },
                { length, height, width }
        };

        for (int[] orient : orientations) {
            int hDim = orient[0];
            int wDim = orient[1];
            int lDim = orient[2];

            int maxLayers = Math.min(quantity, 10);
            for (int layers = 1; layers <= maxLayers; layers++) {
                int itemsPerLayer = (int) Math.ceil((double) quantity / layers);
                int cols = (int) Math.ceil(Math.sqrt(itemsPerLayer));
                int rows = (int) Math.ceil((double) itemsPerLayer / cols);

                if (cols * rows * layers < quantity)
                    continue;

                int boxW = cols * wDim;
                int boxL = rows * lDim;
                int boxH = layers * hDim;

                int boxVolume = boxW * boxH * boxL;
                if (boxVolume < bestVol) {
                    bestVol = boxVolume;
                    bestW = boxW;
                    bestH = boxH;
                    bestL = boxL;
                }
            }
        }

        return new int[]{ bestW + PADDING_CM, bestH + PADDING_CM, bestL + PADDING_CM };
    }

    /**
     * Estimates box dimensions for a list of potentially different items.
     * Uses the item with the largest individual volume as representative
     * and delegates to {@link #estimateBoxDimensions}.
     *
     * @param items list of item maps with keys "width", "height", "length", "quantity"
     * @return int[]{ width, height, length } of the box, each +PADDING_CM
     */
    public static int[] estimateMixedBoxDimensions(List<Map<String, Object>> items) {
        long maxVol = 0;
        int repW = 1;
        int repH = 1;
        int repL = 1;
        long totalVolume = 0;
        int totalQuantity = 0;

        for (Map<String, Object> item : items) {
            int itemW = Integer.parseInt(String.valueOf(item.get("width")));
            int itemH = Integer.parseInt(String.valueOf(item.get("height")));
            int itemL = Integer.parseInt(String.valueOf(item.get("length")));
            int itemQty = ((Number) item.get("quantity")).intValue();
            long itemVol = (long) itemW * itemH * itemL * itemQty;
            totalVolume += itemVol;
            totalQuantity += itemQty;

            if (itemVol > maxVol) {
                maxVol = itemVol;
                repW = itemW;
                repH = itemH;
                repL = itemL;
            }
        }

        long repUnitVol = (long) repW * repH * repL;
        int equivQty = (int) Math.ceil((double) totalVolume / repUnitVol);
        if (equivQty < totalQuantity)
            equivQty = totalQuantity;

        return estimateBoxDimensions(equivQty, repW, repH, repL);
    }
}
