package com.agriconnect.service;
import com.agriconnect.dto.Dtos.*;
import com.agriconnect.entity.*;
import com.agriconnect.exception.ApiException;
import com.agriconnect.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
/** PDF section 4: deal only on confirmation, private history, payment records (no money handling). */
@Service
public class DealService {
 private final DealRepository deals; private final DealPaymentRepository payments;
 private final OfferRepository offers; private final SavedConnectionRepository connections;
 private final CropListingRepository listings; private final BuyerRequirementRepository requirements;
 private final UserRepository users; private final CurrentUserService current;
 public DealService(DealRepository d,DealPaymentRepository p,OfferRepository o,SavedConnectionRepository c,
   CropListingRepository l,BuyerRequirementRepository r,UserRepository u,CurrentUserService cur){
  deals=d;payments=p;offers=o;connections=c;listings=l;requirements=r;users=u;current=cur;}
 @Transactional public DealResponse createDeal(DealRequest r){
  User me=current.require();
  User farmer=users.findById(r.farmerId()).orElseThrow(()->ApiException.notFound("Farmer not found"));
  User buyer=users.findById(r.buyerId()).orElseThrow(()->ApiException.notFound("Buyer not found"));
  validateParties(farmer,buyer,me);
  Deal d=new Deal();
  d.setFarmer(farmer);d.setBuyer(buyer);d.setCropName(r.cropName());
  d.setQuantityQuintals(r.quantityQuintals());d.setAgreedPricePerQuintal(r.agreedPricePerQuintal());
  applyTerms(d,r.qualityNotes(),r.moisturePercent(),r.deliveryLocation(),r.expectedDeliveryDate(),
   r.paymentDueDate(),r.paymentTerms());
  return DealResponse.from(deals.save(d));}
 @Transactional public DealResponse createDealFromOffer(Long offerId,DealFromOfferRequest r){
  Offer offer=participantOfferForUpdate(offerId);
  if(offer.getStatus()!=OfferStatus.ACCEPTED)
   throw ApiException.badRequest("Only accepted offers can be used to create a deal");
  if(deals.existsByAcceptedOfferId(offerId))
   throw ApiException.badRequest("A deal already exists for this accepted offer");
  User farmer;
  User buyer;
  if(offer.getFromUser().getRole()==Role.FARMER&&offer.getToUser().getRole()==Role.BUYER){
   farmer=offer.getFromUser();buyer=offer.getToUser();
  }else if(offer.getFromUser().getRole()==Role.BUYER&&offer.getToUser().getRole()==Role.FARMER){
   farmer=offer.getToUser();buyer=offer.getFromUser();
  }else{
   throw ApiException.badRequest("Accepted offer must be between a farmer and a buyer");
  }
  Deal d=new Deal();
  d.setFarmer(farmer);d.setBuyer(buyer);d.setCropName(offer.getCropName());
  d.setQuantityQuintals(offer.getQuantityQuintals());d.setAgreedPricePerQuintal(offer.getPricePerQuintal());
  d.setAcceptedOffer(offer);
  applyTerms(d,r.qualityNotes(),r.moisturePercent(),r.deliveryLocation(),r.expectedDeliveryDate(),
   r.paymentDueDate(),r.paymentTerms());
  return DealResponse.from(deals.save(d));}
 @Transactional(readOnly=true) public List<DealResponse> myDeals(){
  User me=current.require();
  return deals.findByFarmerIdOrBuyerIdOrderByCreatedAtDesc(me.getId(),me.getId())
   .stream().map(DealResponse::from).toList();}
 @Transactional(readOnly=true) public DealResponse getDeal(Long dealId){
  return DealResponse.from(participantDeal(dealId));}
 @Transactional public DealResponse confirmDeal(Long dealId){
  Deal d=participantDealForUpdate(dealId);
  if(d.getStatus()!=DealStatus.DRAFT)
   throw ApiException.badRequest("Only draft deals can be confirmed");
  User me=current.require();
  if(d.getFarmer().getId().equals(me.getId()))d.setFarmerConfirmed(true);
  else d.setBuyerConfirmed(true);
  if(d.isFarmerConfirmed()&&d.isBuyerConfirmed())d.setStatus(DealStatus.AGREED);
  return DealResponse.from(deals.save(d));}
 @Transactional public DealResponse changeStatus(Long dealId,DealStatusRequest r){
  Deal d=participantDealForUpdate(dealId);
  if(!isAllowedTransition(d.getStatus(),r.status()))
   throw ApiException.badRequest("Invalid deal status transition from "+d.getStatus()+" to "+r.status());
  d.setStatus(r.status());
  return DealResponse.from(deals.save(d));}
 @Transactional public DealPaymentResponse addPayment(Long dealId,DealPaymentRequest r){
  Deal d=participantDealForUpdate(dealId);
  if(d.getStatus()!=DealStatus.AGREED&&d.getStatus()!=DealStatus.IN_PROGRESS
    &&d.getStatus()!=DealStatus.COMPLETED)
   throw ApiException.badRequest("Payment records can be added only to agreed, in-progress, or completed deals");
  DealPayment p=new DealPayment();p.setDeal(d);p.setAmount(r.amount());
  p.setPaymentDate(r.paymentDate());p.setMethod(r.method());p.setNote(r.note());
  payments.saveAndFlush(p);
  BigDecimal paid=payments.sumAmountByDealId(dealId);
  BigDecimal total=d.getQuantityQuintals().multiply(d.getAgreedPricePerQuintal());
  d.setPaymentStatus(paid.compareTo(total)>=0?PaymentStatus.PAID
    :paid.signum()>0?PaymentStatus.PARTIALLY_PAID:PaymentStatus.PENDING);
  deals.save(d);
  return DealPaymentResponse.from(p);}
 @Transactional(readOnly=true) public List<DealPaymentResponse> paymentsOf(Long dealId){
  participantDeal(dealId);
  return payments.findByDealIdOrderByPaymentDateAsc(dealId).stream().map(DealPaymentResponse::from).toList();}
 private void validateParties(User farmer,User buyer,User me){
  if(farmer.getRole()!=Role.FARMER||buyer.getRole()!=Role.BUYER||farmer.getId().equals(buyer.getId()))
   throw ApiException.badRequest("A deal must pair one farmer with one buyer");
  if(!me.getId().equals(farmer.getId())&&!me.getId().equals(buyer.getId()))
   throw ApiException.forbidden("Only deal participants can create a deal record");
 }
 private void applyTerms(Deal d,String qualityNotes,BigDecimal moisturePercent,String deliveryLocation,
   java.time.LocalDate expectedDeliveryDate,java.time.LocalDate paymentDueDate,String paymentTerms){
  d.setQualityNotes(qualityNotes);d.setMoisturePercent(moisturePercent);
  d.setDeliveryLocation(deliveryLocation);d.setExpectedDeliveryDate(expectedDeliveryDate);
  d.setPaymentDueDate(paymentDueDate);d.setPaymentTerms(paymentTerms);
 }
 private boolean isAllowedTransition(DealStatus currentStatus,DealStatus nextStatus){
  return switch(currentStatus){
   case DRAFT -> false;
   case AGREED -> nextStatus==DealStatus.IN_PROGRESS;
   case IN_PROGRESS -> nextStatus==DealStatus.COMPLETED||nextStatus==DealStatus.CANCELLED
     ||nextStatus==DealStatus.DISPUTED;
   case DISPUTED -> nextStatus==DealStatus.COMPLETED||nextStatus==DealStatus.CANCELLED;
   case COMPLETED,CANCELLED -> false;
  };
 }
 private Deal participantDeal(Long dealId){
  User me=current.require();
  Deal d=deals.findById(dealId).orElseThrow(()->ApiException.notFound("Deal not found"));
  if(!me.getId().equals(d.getFarmer().getId())&&!me.getId().equals(d.getBuyer().getId())
     )
   throw ApiException.forbidden("Deal details are private to participants");
  return d;}
 private Deal participantDealForUpdate(Long dealId){
  User me=current.require();
  Deal d=deals.findByIdForUpdate(dealId).orElseThrow(()->ApiException.notFound("Deal not found"));
  if(!me.getId().equals(d.getFarmer().getId())&&!me.getId().equals(d.getBuyer().getId()))
   throw ApiException.forbidden("Deal details are private to participants");
  return d;}
 // ---- optional private negotiation (PDF 3.6): never public bidding ----
 @Transactional public OfferResponse createOffer(OfferRequest r){
  User me=current.require();
  if((r.listingId()==null)==(r.requirementId()==null))
   throw ApiException.badRequest("An offer must refer to exactly one listing or requirement");
  User recipient=users.findById(r.toUserId()).orElseThrow(()->ApiException.notFound("User not found"));
  Offer o=new Offer(); o.setFromUser(me); o.setToUser(recipient);
  if(r.listingId()!=null){
   CropListing listing=listings.findById(r.listingId())
    .orElseThrow(()->ApiException.notFound("Listing not found"));
   if(me.getRole()!=Role.BUYER||!listing.getFarmer().getId().equals(recipient.getId()))
    throw ApiException.forbidden("Only a buyer can offer to the owner of a listing");
   if(listing.getStatus()!=ListingStatus.AVAILABLE&&listing.getStatus()!=ListingStatus.PARTIALLY_SOLD)
    throw ApiException.badRequest("This listing is not accepting offers");
   if(!listing.getCropName().equalsIgnoreCase(r.cropName())
      ||r.quantityQuintals().compareTo(listing.getQuantityQuintals())>0)
    throw ApiException.badRequest("Offer crop or quantity does not match the listing");
   o.setListing(listing);
  }else{
   BuyerRequirement requirement=requirements.findById(r.requirementId())
    .orElseThrow(()->ApiException.notFound("Requirement not found"));
   if(me.getRole()!=Role.FARMER||!requirement.getBuyer().getId().equals(recipient.getId()))
    throw ApiException.forbidden("Only a farmer can offer to the owner of a requirement");
   if(requirement.getStatus()!=RequirementStatus.OPEN)
    throw ApiException.badRequest("This requirement is not accepting offers");
   if(!requirement.getCropName().equalsIgnoreCase(r.cropName())
      ||r.quantityQuintals().compareTo(requirement.getRequiredQuantityQuintals())>0)
    throw ApiException.badRequest("Offer crop or quantity does not match the requirement");
   o.setRequirement(requirement);
  }
  o.setCropName(r.cropName());o.setQuantityQuintals(r.quantityQuintals());
  o.setPricePerQuintal(r.pricePerQuintal());o.setMessage(r.message());
  return OfferResponse.from(offers.save(o));}
 @Transactional(readOnly=true) public List<OfferResponse> myOffers(){
  User me=current.require();
  return offers.findByFromUserIdOrToUserIdOrderByCreatedAtDesc(me.getId(),me.getId())
   .stream().map(OfferResponse::from).toList();}
 @Transactional public OfferResponse counterOffer(Long offerId,CounterOfferRequest r){
  Offer parent=participantOffer(offerId); User me=current.require();
  if(!parent.getToUser().getId().equals(me.getId()))
   throw ApiException.forbidden("Only the recipient can counter an offer");
  if(parent.getStatus()!=OfferStatus.PENDING)
   throw ApiException.badRequest("Only pending offers can be countered");
  BigDecimal counterQuantity=r.quantityQuintals()==null?parent.getQuantityQuintals():r.quantityQuintals();
  if(parent.getListing()!=null){
   if(parent.getListing().getStatus()!=ListingStatus.AVAILABLE
      &&parent.getListing().getStatus()!=ListingStatus.PARTIALLY_SOLD)
    throw ApiException.badRequest("This listing is no longer accepting offers");
   if(counterQuantity.compareTo(parent.getListing().getQuantityQuintals())>0)
    throw ApiException.badRequest("Counter quantity exceeds the listing quantity");
  }else if(parent.getRequirement()!=null){
   if(parent.getRequirement().getStatus()!=RequirementStatus.OPEN)
    throw ApiException.badRequest("This requirement is no longer accepting offers");
   if(counterQuantity.compareTo(parent.getRequirement().getRequiredQuantityQuintals())>0)
    throw ApiException.badRequest("Counter quantity exceeds the requirement quantity");
  }
  Offer o=new Offer(); o.setFromUser(me);
  o.setToUser(parent.getFromUser());
  o.setCropName(parent.getCropName());
  o.setQuantityQuintals(counterQuantity);
  o.setPricePerQuintal(r.pricePerQuintal()); o.setMessage(r.message()); o.setParentOffer(parent);
  o.setListing(parent.getListing()); o.setRequirement(parent.getRequirement());
  parent.setStatus(OfferStatus.COUNTERED); offers.save(parent);
  return OfferResponse.from(offers.save(o));}
 @Transactional public OfferResponse respondOffer(Long offerId,boolean accept){
  Offer o=participantOffer(offerId);
  if(!o.getToUser().getId().equals(current.require().getId()))
   throw ApiException.forbidden("Only the receiver can accept/reject an offer");
  if(o.getStatus()!=OfferStatus.PENDING)
   throw ApiException.badRequest("Only pending offers can be accepted or rejected");
  o.setStatus(accept?OfferStatus.ACCEPTED:OfferStatus.REJECTED);
  return OfferResponse.from(offers.save(o));}
 private Offer participantOffer(Long id){
  User me=current.require();
  Offer o=offers.findById(id).orElseThrow(()->ApiException.notFound("Offer not found"));
  if(!me.getId().equals(o.getFromUser().getId())&&!me.getId().equals(o.getToUser().getId()))
   throw ApiException.forbidden("Offers are private");
  return o;}
 private Offer participantOfferForUpdate(Long id){
  User me=current.require();
  Offer o=offers.findByIdForUpdate(id).orElseThrow(()->ApiException.notFound("Offer not found"));
  if(!me.getId().equals(o.getFromUser().getId())&&!me.getId().equals(o.getToUser().getId()))
   throw ApiException.forbidden("Offers are private");
  return o;}
 // ---- saved repeat connections (PDF 4.2) ----
 @Transactional public ConnectionResponse saveConnection(ConnectionRequest r){
  User me=current.require();
  User other=users.findById(r.connectionUserId()).orElseThrow(()->ApiException.notFound("User not found"));
  if(me.getId().equals(other.getId())
    ||!((me.getRole()==Role.FARMER&&other.getRole()==Role.BUYER)
      ||(me.getRole()==Role.BUYER&&other.getRole()==Role.FARMER)))
   throw ApiException.badRequest("Saved connections must pair a farmer with a buyer");
  if(connections.existsByOwnerIdAndConnectionId(me.getId(),other.getId()))
   throw ApiException.badRequest("Connection already saved");
  SavedConnection c=new SavedConnection(); c.setOwner(me);c.setConnection(other);c.setNote(r.note());
  connections.save(c);
  return new ConnectionResponse(c.getId(),other.getId(),other.getName(),other.getRole(),other.getDistrict(),c.getNote());}
 @Transactional(readOnly=true) public List<ConnectionResponse> myConnections(){
  return connections.findByOwnerId(current.require().getId()).stream()
   .map(c->new ConnectionResponse(c.getId(),c.getConnection().getId(),c.getConnection().getName(),
     c.getConnection().getRole(),c.getConnection().getDistrict(),c.getNote())).toList();}
 @Transactional(readOnly=true) public List<DealResponse> dealsWithConnection(Long connectionRecordId){
  User me=current.require();
  SavedConnection connection=connections.findById(connectionRecordId)
   .orElseThrow(()->ApiException.notFound("Connection not found"));
  if(!connection.getOwner().getId().equals(me.getId()))
   throw ApiException.forbidden("Not your connection");
  Long otherId=connection.getConnection().getId();
  List<Deal> history;
  if(me.getRole()==Role.FARMER){
   history=deals.findByFarmerIdAndBuyerIdOrderByCreatedAtDesc(me.getId(),otherId);
  }else if(me.getRole()==Role.BUYER){
   history=deals.findByFarmerIdAndBuyerIdOrderByCreatedAtDesc(otherId,me.getId());
  }else{
   throw ApiException.forbidden("Only farmers and buyers can view connection deal history");
  }
  return history.stream().map(DealResponse::from).toList();}
 @Transactional public void removeConnection(Long id){
  SavedConnection c=connections.findById(id).orElseThrow(()->ApiException.notFound("Connection not found"));
  if(!c.getOwner().getId().equals(current.require().getId()))
   throw ApiException.forbidden("Not your connection");
  connections.delete(c);}
 // ---- private transaction history (PDF 4.3) ----
 @Transactional(readOnly=true) public HistoryResponse myHistory(){
  User me=current.require();
  var myListings=listings.findAllByFarmer_Id(me.getId()).stream().map(ListingResponse::from).toList();
  var myReqs=requirements.findAllByBuyer_Id(me.getId()).stream().map(RequirementResponse::from).toList();
  var myDealResponses=deals.findByFarmerIdOrBuyerIdOrderByCreatedAtDesc(me.getId(),me.getId())
   .stream().map(DealResponse::from).toList();
  var myOfferResponses=offers.findByFromUserIdOrToUserIdOrderByCreatedAtDesc(me.getId(),me.getId())
   .stream().map(OfferResponse::from).toList();
  return new HistoryResponse(myListings,myReqs,myDealResponses,myOfferResponses);}
}
