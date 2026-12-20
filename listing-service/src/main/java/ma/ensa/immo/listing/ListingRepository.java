package ma.ensa.immo.listing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface ListingRepository extends JpaRepository<Listing,Long>, JpaSpecificationExecutor<Listing> {
    boolean existsByPropertyIdAndTransactionTypeAndStatus(Long propertyId, Listing.TransactionType t, Listing.ListingStatus s);
}
