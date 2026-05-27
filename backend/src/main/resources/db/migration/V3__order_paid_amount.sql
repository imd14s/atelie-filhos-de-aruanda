-- Tracks the actual amount the payment provider charged (filled from the
-- approved webhook). Differs from final_total in edge cases such as a
-- provider-side discount the backend did not recognize; refunds should
-- target paid_amount, not the local total.
ALTER TABLE orders ADD COLUMN paid_amount NUMERIC(19, 2);
