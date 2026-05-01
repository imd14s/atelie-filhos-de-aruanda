package com.atelie.ecommerce.infrastructure.presistence.mapper;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.blog.model.BlogPost;
import com.atelie.ecommerce.domain.blog.model.BlogCategory;
import com.atelie.ecommerce.domain.blog.model.BlogComment;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.catalog.model.Review;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.mapper.BlogPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogPostEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogCategoryEntity;
import com.atelie.ecommerce.infrastructure.persistence.blog.BlogCommentEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.NewsletterPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.NewsletterSubscriberEntity;
import com.atelie.ecommerce.infrastructure.persistence.review.mapper.ReviewPersistenceMapper;
import com.atelie.ecommerce.infrastructure.persistence.review.ReviewEntity;

@SpringBootTest(classes = {
        AffiliatePersistenceMapper.class,
        BlogPersistenceMapper.class,
        NewsletterPersistenceMapper.class,
        ReviewPersistenceMapper.class
})
@ActiveProfiles("test")
@DisplayName("Persistence Mappers Batch 2 - DDT Tests")
class PersistenceMappersBatch2DDTTest {

    @Autowired(required = false)
    private AffiliatePersistenceMapper affiliatePersistenceMapper;

    @Autowired(required = false)
    private BlogPersistenceMapper blogPersistenceMapper;

    @Autowired(required = false)
    private NewsletterPersistenceMapper newsletterPersistenceMapper;

    @Autowired(required = false)
    private ReviewPersistenceMapper reviewPersistenceMapper;

    @Nested
    @DisplayName("[CF] AffiliatePersistenceMapper - Happy Path")
    class AffiliatePersistenceMapperHappyPath {

        private AffiliateEntity affiliateEntity;
        private Affiliate affiliateDomain;

        @BeforeEach
        void setUp() {
            UUID affiliateId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();

            affiliateDomain = Affiliate.builder()
                    .id(affiliateId)
                    .userId(userId)
                    .name("Affiliate Creator")
                    .email("affiliate@example.com")
                    .status(AffiliateStatus.APPROVED)
                    .code("AFF123")
                    .commissionRate(BigDecimal.valueOf(5.0))
                    .appliedAt(LocalDateTime.now().minusDays(30))
                    .approvedAt(LocalDateTime.now().minusDays(25))
                    .bankCode("001")
                    .bankAgency("0001")
                    .bankAccount("12345678")
                    .bankAccountType("CHECKING")
                    .createdAt(LocalDateTime.now())
                    .build();

            affiliateEntity = new AffiliateEntity();
            affiliateEntity.setId(affiliateId);
            affiliateEntity.setUserId(userId);
            affiliateEntity.setName("Affiliate Creator");
            affiliateEntity.setEmail("affiliate@example.com");
            affiliateEntity.setStatus("APPROVED");
            affiliateEntity.setCode("AFF123");
            affiliateEntity.setCommissionRate(BigDecimal.valueOf(5.0));
            affiliateEntity.setCreatedAt(LocalDateTime.now());
        }

        @Test
        @DisplayName("Should map Affiliate domain to AffiliateEntity correctly")
        void toEntity_MapAffiliateDomainToEntity() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateEntity result = affiliatePersistenceMapper.toEntity(affiliateDomain);

            assertNotNull(result);
            assertEquals(affiliateDomain.getId(), result.getId());
            assertEquals(affiliateDomain.getName(), result.getName());
            assertEquals("APPROVED", result.getStatus());
        }

        @Test
        @DisplayName("Should map AffiliateEntity to Affiliate domain correctly")
        void toDomain_MapAffiliateEntityToDomain() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            Affiliate result = affiliatePersistenceMapper.toDomain(affiliateEntity);

            assertNotNull(result);
            assertEquals(affiliateEntity.getId(), result.getId());
            assertEquals(affiliateEntity.getName(), result.getName());
            assertEquals(AffiliateStatus.APPROVED, result.getStatus());
        }

        @Test
        @DisplayName("Should preserve data in round-trip Domain -> Entity -> Domain")
        void roundTrip_PreserveDataInRoundTrip() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateEntity entity = affiliatePersistenceMapper.toEntity(affiliateDomain);
            Affiliate result = affiliatePersistenceMapper.toDomain(entity);

            assertEquals(affiliateDomain.getId(), result.getId());
            assertEquals(affiliateDomain.getName(), result.getName());
            assertEquals(affiliateDomain.getStatus(), result.getStatus());
        }

        @Test
        @DisplayName("Should map AffiliateCoupon correctly")
        void toDomainAffiliateCoupon_MapAffiliateCoupon() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateCouponEntity couponEntity = new AffiliateCouponEntity();
            couponEntity.setId(UUID.randomUUID());
            couponEntity.setAffiliateId(affiliateEntity.getId());
            couponEntity.setCouponId(UUID.randomUUID());
            couponEntity.setDiscountPercentage(10.0);
            couponEntity.setCreatedAt(LocalDateTime.now());

            AffiliateCoupon result = affiliatePersistenceMapper.toDomain(couponEntity);

            assertNotNull(result);
            assertEquals(couponEntity.getId(), result.getId());
            assertEquals(10.0, result.getDiscountPercentage());
        }

        @Test
        @DisplayName("Should map AffiliateCommission correctly")
        void toDomainAffiliateCommission_MapAffiliateCommission() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateCommissionEntity commissionEntity = new AffiliateCommissionEntity();
            commissionEntity.setId(UUID.randomUUID());
            commissionEntity.setAffiliateId(affiliateEntity.getId());
            commissionEntity.setOrderId(UUID.randomUUID());
            commissionEntity.setValue(BigDecimal.valueOf(50.0));
            commissionEntity.setStatus("PENDING");
            commissionEntity.setCreatedAt(LocalDateTime.now());

            AffiliateCommission result = affiliatePersistenceMapper.toDomain(commissionEntity);

            assertNotNull(result);
            assertEquals(commissionEntity.getId(), result.getId());
            assertEquals(0, BigDecimal.valueOf(50.0).compareTo(result.getValue()));
            assertEquals(CommissionStatus.PENDING, result.getStatus());
        }
    }

    @Nested
    @DisplayName("[BC] AffiliatePersistenceMapper - Boundary Cases")
    class AffiliatePersistenceMapperBoundaryCases {

        @Test
        @DisplayName("Should not throw NPE when AffiliateEntity has null fields")
        void toDomain_HandleNullFields() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateEntity entity = new AffiliateEntity();
            entity.setId(UUID.randomUUID());
            entity.setName(null);
            entity.setStatus(null);

            assertDoesNotThrow(() -> affiliatePersistenceMapper.toDomain(entity));
        }

        @Test
        @DisplayName("Should handle null status gracefully")
        void toDomain_HandleNullStatus() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateEntity entity = new AffiliateEntity();
            entity.setId(UUID.randomUUID());
            entity.setStatus(null);

            Affiliate result = affiliatePersistenceMapper.toDomain(entity);
            assertNull(result.getStatus());
        }

        @Test
        @DisplayName("Should handle invalid status gracefully")
        void toDomain_HandleInvalidStatus() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateEntity entity = new AffiliateEntity();
            entity.setId(UUID.randomUUID());
            entity.setStatus("INVALID_STATUS");

            Affiliate result = affiliatePersistenceMapper.toDomain(entity);
            assertNull(result.getStatus());
        }

        @Test
        @DisplayName("Should handle null AffiliateCouponEntity")
        void toDomain_HandleNullCouponEntity() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateCoupon result = affiliatePersistenceMapper.toDomain((AffiliateCouponEntity) null);
            assertNull(result);
        }

        @Test
        @DisplayName("Should handle null AffiliateCommissionEntity")
        void toDomain_HandleNullCommissionEntity() {
            if (affiliatePersistenceMapper == null) {
                fail("AffiliatePersistenceMapper not available - check Spring context");
            }
            AffiliateCommission result = affiliatePersistenceMapper.toDomain((AffiliateCommissionEntity) null);
            assertNull(result);
        }
    }

    @Nested
    @DisplayName("[CF] BlogPersistenceMapper - Happy Path")
    class BlogPersistenceMapperHappyPath {

        private BlogPostEntity blogPostEntity;
        private BlogPost blogPostDomain;

        @BeforeEach
        void setUp() {
            UUID postId = UUID.randomUUID();
            UUID categoryId = UUID.randomUUID();
            blogPostDomain = BlogPost.builder()
                    .id(postId)
                    .title("Blog Post Title")
                    .slug("blog-post-title")
                    .content("This is the blog post content")
                    .coverImageUrl("https://example.com/cover.jpg")
                    .categoryId(categoryId)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            blogPostEntity = new BlogPostEntity();
            blogPostEntity.setId(postId);
            blogPostEntity.setTitle("Blog Post Title");
            blogPostEntity.setSlug("blog-post-title");
            blogPostEntity.setContent("This is the blog post content");
            blogPostEntity.setCoverImageUrl("https://example.com/cover.jpg");
            blogPostEntity.setCategoryId(categoryId);
            blogPostEntity.setActive(true);
            blogPostEntity.setCreatedAt(LocalDateTime.now());
        }

        @Test
        @DisplayName("Should map BlogPost domain to BlogPostEntity correctly")
        void toEntity_MapBlogPostDomainToEntity() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogPostEntity result = blogPersistenceMapper.toEntity(blogPostDomain);

            assertNotNull(result);
            assertEquals(blogPostDomain.getId(), result.getId());
            assertEquals(blogPostDomain.getTitle(), result.getTitle());
        }

        @Test
        @DisplayName("Should map BlogPostEntity to BlogPost domain correctly")
        void toDomain_MapBlogPostEntityToDomain() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogPost result = blogPersistenceMapper.toDomain(blogPostEntity);

            assertNotNull(result);
            assertEquals(blogPostEntity.getId(), result.getId());
            assertEquals(blogPostEntity.getTitle(), result.getTitle());
        }

        @Test
        @DisplayName("Should preserve data in round-trip Domain -> Entity -> Domain")
        void roundTrip_PreserveDataInRoundTrip() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogPostEntity entity = blogPersistenceMapper.toEntity(blogPostDomain);
            BlogPost result = blogPersistenceMapper.toDomain(entity);

            assertEquals(blogPostDomain.getId(), result.getId());
            assertEquals(blogPostDomain.getTitle(), result.getTitle());
            assertEquals(blogPostDomain.getSlug(), result.getSlug());
        }

        @Test
        @DisplayName("Should map BlogCategory correctly")
        void toDomainCategory_MapBlogCategory() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogCategoryEntity categoryEntity = new BlogCategoryEntity();
            categoryEntity.setId(UUID.randomUUID());
            categoryEntity.setName("Category Name");
            categoryEntity.setActive(true);
            categoryEntity.setCreatedAt(LocalDateTime.now());

            BlogCategory result = blogPersistenceMapper.toDomain(categoryEntity);

            assertNotNull(result);
            assertEquals(categoryEntity.getId(), result.getId());
            assertEquals(categoryEntity.getName(), result.getName());
        }

        @Test
        @DisplayName("Should map BlogComment correctly")
        void toDomainComment_MapBlogComment() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogCommentEntity commentEntity = new BlogCommentEntity();
            commentEntity.setId(UUID.randomUUID());
            commentEntity.setContent("This is a comment");
            commentEntity.setStatus("APPROVED");
            commentEntity.setCreatedAt(LocalDateTime.now());

            BlogComment result = blogPersistenceMapper.toDomain(commentEntity);

            assertNotNull(result);
            assertEquals(commentEntity.getId(), result.getId());
            assertEquals(commentEntity.getContent(), result.getContent());
        }
    }

    @Nested
    @DisplayName("[BC] BlogPersistenceMapper - Boundary Cases")
    class BlogPersistenceMapperBoundaryCases {

        @Test
        @DisplayName("Should not throw NPE when BlogPostEntity has null fields")
        void toDomain_HandleNullFields() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogPostEntity entity = new BlogPostEntity();
            entity.setId(UUID.randomUUID());
            entity.setTitle(null);
            entity.setContent(null);

            assertDoesNotThrow(() -> blogPersistenceMapper.toDomain(entity));
        }

        @Test
        @DisplayName("Should not throw NPE when BlogCategoryEntity has null fields")
        void toDomainCategory_HandleNullFields() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            BlogCategoryEntity entity = new BlogCategoryEntity();
            entity.setId(UUID.randomUUID());
            entity.setName(null);

            assertDoesNotThrow(() -> blogPersistenceMapper.toDomain(entity));
        }

        @Test
        @DisplayName("Should handle empty list of posts")
        void toDomainPostList_HandleEmptyList() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            List<BlogPostEntity> entities = new ArrayList<>();
            List<BlogPost> result = blogPersistenceMapper.toDomainPostList(entities);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should handle null list of posts")
        void toDomainPostList_HandleNullList() {
            if (blogPersistenceMapper == null) {
                fail("BlogPersistenceMapper not available - check Spring context");
            }
            List<BlogPost> result = blogPersistenceMapper.toDomainPostList(null);
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("[CF] NewsletterPersistenceMapper - Happy Path")
    class NewsletterPersistenceMapperHappyPath {

        private NewsletterSubscriberEntity subscriberEntity;
        private NewsletterSubscriber subscriberDomain;

        @BeforeEach
        void setUp() {
            UUID subscriberId = UUID.randomUUID();
            subscriberDomain = NewsletterSubscriber.builder()
                    .id(subscriberId)
                    .email("subscriber@example.com")
                    .active(true)
                    .subscribedAt(LocalDateTime.now())
                    .build();

            subscriberEntity = new NewsletterSubscriberEntity();
            subscriberEntity.setId(subscriberId);
            subscriberEntity.setEmail("subscriber@example.com");
            subscriberEntity.setActive(true);
            subscriberEntity.setSubscribedAt(LocalDateTime.now());
        }

        @Test
        @DisplayName("Should map NewsletterSubscriber domain to NewsletterSubscriberEntity correctly")
        void toEntity_MapNewsletterSubscriberDomainToEntity() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            NewsletterSubscriberEntity result = newsletterPersistenceMapper.toEntity(subscriberDomain);

            assertNotNull(result);
            assertEquals(subscriberDomain.getId(), result.getId());
            assertEquals(subscriberDomain.getEmail(), result.getEmail());
        }

        @Test
        @DisplayName("Should map NewsletterSubscriberEntity to NewsletterSubscriber domain correctly")
        void toDomain_MapNewsletterSubscriberEntityToDomain() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            NewsletterSubscriber result = newsletterPersistenceMapper.toDomain(subscriberEntity);

            assertNotNull(result);
            assertEquals(subscriberEntity.getId(), result.getId());
            assertEquals(subscriberEntity.getEmail(), result.getEmail());
        }

        @Test
        @DisplayName("Should preserve data in round- trip Domain -> Entity -> Domain")
        void roundTrip_PreserveDataInRoundTrip() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            NewsletterSubscriberEntity entity = newsletterPersistenceMapper.toEntity(subscriberDomain);
            NewsletterSubscriber result = newsletterPersistenceMapper.toDomain(entity);

            assertEquals(subscriberDomain.getId(), result.getId());
            assertEquals(subscriberDomain.getEmail(), result.getEmail());
            assertEquals(subscriberDomain.getActive(), result.getActive());
        }

        @Test
        @DisplayName("Should map list of subscribers correctly")
        void toDomainList_MapSubscriberList() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            List<NewsletterSubscriberEntity> entities = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                NewsletterSubscriberEntity entity = new NewsletterSubscriberEntity();
                entity.setId(UUID.randomUUID());
                entity.setEmail("subscriber" + i + "@example.com");
                entity.setActive(true);
                entities.add(entity);
            }

            List<NewsletterSubscriber> result = newsletterPersistenceMapper.toDomainList(entities);

            assertEquals(5, result.size());
        }
    }

    @Nested
    @DisplayName("[BC] NewsletterPersistenceMapper - Boundary Cases")
    class NewsletterPersistenceMapperBoundaryCases {

        @Test
        @DisplayName("Should not throw NPE when NewsletterSubscriberEntity has null fields")
        void toDomain_HandleNullFields() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            NewsletterSubscriberEntity entity = new NewsletterSubscriberEntity();
            entity.setId(UUID.randomUUID());
            entity.setEmail(null);

            assertDoesNotThrow(() -> newsletterPersistenceMapper.toDomain(entity));
        }

        @Test
        @DisplayName("Should handle empty list of subscribers")
        void toDomainList_HandleEmptyList() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            List<NewsletterSubscriberEntity> entities = new ArrayList<>();
            List<NewsletterSubscriber> result = newsletterPersistenceMapper.toDomainList(entities);
            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("Should handle null list of subscribers")
        void toDomainList_HandleNullList() {
            if (newsletterPersistenceMapper == null) {
                fail("NewsletterPersistenceMapper not available - check Spring context");
            }
            List<NewsletterSubscriber> result = newsletterPersistenceMapper.toDomainList(null);
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }

    @Nested
    @DisplayName("[CF] ReviewPersistenceMapper - Happy Path")
    class ReviewPersistenceMapperHappyPath {

        private ReviewEntity reviewEntity;

        @BeforeEach
        void setUp() {
            reviewEntity = new ReviewEntity();
            reviewEntity.setId(UUID.randomUUID());
            reviewEntity.setRating(5);
            reviewEntity.setComment("Great product!");
            reviewEntity.setStatus("APPROVED");
            reviewEntity.setCreatedAt(LocalDateTime.now());
        }

        @Test
        @DisplayName("Should map ReviewEntity to Review domain correctly")
        void toDomain_MapReviewEntityToDomain() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            Review result = reviewPersistenceMapper.toDomain(reviewEntity);

            assertNotNull(result);
            assertEquals(reviewEntity.getId(), result.getId());
            assertEquals(reviewEntity.getRating(), result.getRating());
            assertEquals(reviewEntity.getComment(), result.getComment());
            assertTrue(result.isApproved());
        }

        @Test
        @DisplayName("Should preserve rating in mapping")
        void toDomain_PreserveRating() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            Review result = reviewPersistenceMapper.toDomain(reviewEntity);

            assertEquals(5, result.getRating());
        }

        @Test
        @DisplayName("Should preserve approval status in mapping")
        void toDomain_PreserveApprovalStatus() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            reviewEntity.setStatus("PENDING");
            Review result = reviewPersistenceMapper.toDomain(reviewEntity);
            assertFalse(result.isApproved());

            reviewEntity.setStatus("APPROVED");
            result = reviewPersistenceMapper.toDomain(reviewEntity);
            assertTrue(result.isApproved());
        }
    }

    @Nested
    @DisplayName("[BC] ReviewPersistenceMapper - Boundary Cases")
    class ReviewPersistenceMapperBoundaryCases {

        @Test
        @DisplayName("Should not throw NPE when ReviewEntity has null fields")
        void toDomain_HandleNullFields() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            ReviewEntity entity = new ReviewEntity();
            entity.setId(UUID.randomUUID());
            entity.setRating(null);
            entity.setComment(null);
            entity.setStatus(null);

            assertDoesNotThrow(() -> reviewPersistenceMapper.toDomain(entity));
        }

        @Test
        @DisplayName("Should handle empty media list")
        void toDomain_HandleEmptyMedia() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            ReviewEntity entity = new ReviewEntity();
            entity.setId(UUID.randomUUID());
            entity.setRating(4);
            entity.setMedia(null);

            Review result = reviewPersistenceMapper.toDomain(entity);
            assertNotNull(result.getMediaUrls());
        }

        @Test
        @DisplayName("Should return null for null ReviewEntity")
        void toDomain_HandleNullEntity() {
            if (reviewPersistenceMapper == null) {
                fail("ReviewPersistenceMapper not available - check Spring context");
            }
            Review result = reviewPersistenceMapper.toDomain(null);
            assertNull(result);
        }
    }
}