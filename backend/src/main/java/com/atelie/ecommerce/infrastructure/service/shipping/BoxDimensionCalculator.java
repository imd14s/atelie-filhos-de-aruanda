package com.atelie.ecommerce.infrastructure.service.shipping;

import java.util.List;
import java.util.Map;

public final class BoxDimensionCalculator {

    private static final int PADDING_CM = 3;
    private static final int MIN_DIMENSION_CM = 16;

    private BoxDimensionCalculator() {
    }

    public static int[] estimateBoxDimensions(int quantity, int width, int height, int length) {
        int bestVol = Integer.MAX_VALUE;
        int bestW = MIN_DIMENSION_CM;
        int bestH = MIN_DIMENSION_CM;
        int bestL = MIN_DIMENSION_CM;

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

                boxW = Math.max(boxW, MIN_DIMENSION_CM);
                boxH = Math.max(boxH, MIN_DIMENSION_CM);
                boxL = Math.max(boxL, MIN_DIMENSION_CM);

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

    public static int[] estimateMixedBoxDimensions(List<Map<String, Object>> items) {
        long maxVol = 0;
        int repW = MIN_DIMENSION_CM;
        int repH = MIN_DIMENSION_CM;
        int repL = MIN_DIMENSION_CM;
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
