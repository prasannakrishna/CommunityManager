package com.bhagwat.retail.community.repository;
import com.bhagwat.retail.community.entity.Community;
import com.bhagwat.retail.community.entity.CustomerCommunityMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerCommunityMappingRepository extends JpaRepository<CustomerCommunityMapping, Long> {
    // Corrected method to find mappings by customerId (String/UUID)
    List<CustomerCommunityMapping> findByCustomerId(UUID customerId);

    // Corrected method to find a specific mapping by community and customerId
    Optional<CustomerCommunityMapping> findByCommunityAndCustomerId(Community community, UUID customerId);

    // A helpful new method to find a user's specific role in a community
    Optional<CustomerCommunityMapping> findByCommunityAndCustomerIdAndRole(Community community, UUID customerId, CustomerCommunityMapping.Role role);

    /**
     * Finds all Community entities associated with a given customer ID.
     * The method uses a custom query to select only the 'community' objects
     * from the mapping records, making it more efficient.
     *
     * @param customerId The UUID of the customer.
     * @return A list of Community entities.
     */
    @Query("SELECT ccm.community FROM CustomerCommunityMapping ccm WHERE ccm.customerId = :customerId")
    List<Community> findCommunitiesByCustomerId(UUID customerId);

    /**
     * Finds all customer IDs associated with a given community ID.
     * This method retrieves only the customer UUIDs, avoiding the need to
     * load entire Community and Customer entities.
     *
     * @param communityId The ID of the community.
     * @return A list of UUIDs representing the customers.
     */
    @Query("SELECT ccm.customerId FROM CustomerCommunityMapping ccm WHERE ccm.community.id = :communityId")
    List<UUID> findCustomerIdsByCommunityId(Long communityId);

    List<CustomerCommunityMapping> findByCustomerIdAndRole(UUID customerId, CustomerCommunityMapping.Role role);

    /**
     * Finds a single mapping for a specific customer and community.
     *
     * @param customerId The ID of the customer.
     * @param communityId The ID of the community.
     * @return An Optional containing the mapping, or empty if not found.
     */
    Optional<CustomerCommunityMapping> findByCustomerIdAndCommunityId(UUID customerId, Long communityId);

    /**
     * Deletes a mapping for a specific customer and community.
     *
     * @param customerId The ID of the customer.
     * @param communityId The ID of the community.
     */
    @Transactional
    void deleteByCustomerIdAndCommunityId(UUID customerId, Long communityId);


    /** Memberships without a member code, oldest first (joined date, then id): the backfill's work list. */
    @Query("SELECT m FROM CustomerCommunityMapping m WHERE m.memberCode IS NULL ORDER BY m.joinedDate ASC, m.id ASC")
    List<CustomerCommunityMapping> findWithoutMemberCode(org.springframework.data.domain.Pageable page);
}
