package com.atelie.ecommerce.domain.marketing.model;

public record MarketingMetricsVO(
    long totalRegistrations,
    long verifiedUsers,
    long emailsSent,
    long totalNewsletter
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long totalRegistrations;
        private long verifiedUsers;
        private long emailsSent;
        private long totalNewsletter;

        public Builder totalRegistrations(long totalRegistrations) {
            this.totalRegistrations = totalRegistrations;
            return this;
        }

        public Builder verifiedUsers(long verifiedUsers) {
            this.verifiedUsers = verifiedUsers;
            return this;
        }

        public Builder emailsSent(long emailsSent) {
            this.emailsSent = emailsSent;
            return this;
        }

        public Builder totalNewsletter(long totalNewsletter) {
            this.totalNewsletter = totalNewsletter;
            return this;
        }

        public MarketingMetricsVO build() {
            return new MarketingMetricsVO(
                totalRegistrations,
                verifiedUsers,
                emailsSent,
                totalNewsletter
            );
        }
    }
}