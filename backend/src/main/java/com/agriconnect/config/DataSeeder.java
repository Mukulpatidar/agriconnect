package com.agriconnect.config;
import com.agriconnect.entity.*;
import com.agriconnect.repository.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
/** Demo seed data only. All names/prices are SAMPLE data, not real users or live mandi prices. */
@Component
@Profile("dev")
public class DataSeeder implements CommandLineRunner {
 private static final Logger log=LoggerFactory.getLogger(DataSeeder.class);
 private final UserRepository users; private final CropListingRepository listings;
 private final BuyerRequirementRepository requirements; private final MandiPriceRepository mandi;
 private final CropRepository crops; private final VehicleRepository vehicles;
 private final CropSeasonRepository seasons; private final ExpenseRepository expenses;
 private final PasswordEncoder encoder; private final boolean seed;
 public DataSeeder(UserRepository u,CropListingRepository l,BuyerRequirementRepository r,
   MandiPriceRepository m,CropRepository c,VehicleRepository v,CropSeasonRepository s,
   ExpenseRepository e,PasswordEncoder enc,@Value("${app.seed-demo-data:true}") boolean seed){
  users=u;listings=l;requirements=r;mandi=m;crops=c;vehicles=v;seasons=s;expenses=e;encoder=enc;this.seed=seed;}
 @Override public void run(String... args){
  if(!seed||users.count()>0) return;
  User farmer=user("Demo Farmer","farmer@demo.agriconnect","9876543210",Role.FARMER,"Indore","Demo Village");
  User buyer=user("Demo Buyer Traders","buyer@demo.agriconnect","9876543211",Role.BUYER,"Indore",null);
  buyer.setBusinessName("Demo Buyer Traders");buyer.setBusinessLocation("Indore");
  buyer.setCropsPurchased("Soybean,Wheat,Garlic");users.save(buyer);
  User transport=user("Demo Transport","transport@demo.agriconnect","9876543212",Role.TRANSPORT_PROVIDER,"Indore",null);
  transport.setServiceAreas("Indore, Ujjain, Dewas");users.save(transport);
  user("Demo Admin","admin@demo.agriconnect","9876543213",Role.ADMIN,"Indore",null);
  for(String[] c:new String[][]{{"Soybean","Oilseed"},{"Wheat","Cereal"},{"Garlic","Vegetable"},{"Onion","Vegetable"},{"Maize","Cereal"}}){
   Crop crop=new Crop();crop.setName(c[0]);crop.setCategory(c[1]);crops.save(crop);}
  listing(farmer,"Soybean","40","4600","Clean, FAQ quality","10.5","Indore");
  listing(farmer,"Wheat","25","2450","Sharbati, good grain size","11","Indore");
  listing(farmer,"Garlic","12","8200","Medium size bulbs","9","Indore");
  requirement(buyer,"Soybean","50","4550","Indore");
  requirement(buyer,"Wheat","30","2400","Indore");
  mandiPrice("Soybean","Indore Mandi","Indore","Madhya Pradesh","4400","4750","4580");
  mandiPrice("Wheat","Indore Mandi","Indore","Madhya Pradesh","2300","2560","2420");
  mandiPrice("Garlic","Mandsaur Mandi","Mandsaur","Madhya Pradesh","7200","9100","8150");
  Vehicle v=new Vehicle();v.setProvider(transport);v.setVehicleType("Mini Truck");
  v.setRegistrationNumber("MP-DEMO-0001");v.setLoadCapacityQuintals(new BigDecimal("30"));
  v.setServiceAreas("Indore, Ujjain, Dewas");v.setIndicativeRatePerKm(new BigDecimal("60"));vehicles.save(v);
  CropSeason season=new CropSeason();season.setFarmer(farmer);season.setCropName("Soybean");
  season.setSeasonLabel("Kharif 2026 (demo)");season.setEstimatedRevenue(new BigDecimal("184000"));
  seasons.save(season);
  expense(season,ExpenseCategory.SEEDS,"18000","Demo seed cost");
  expense(season,ExpenseCategory.FERTILIZER,"14000","Demo fertilizer cost");
  expense(season,ExpenseCategory.LABOUR,"22000","Demo labour cost");
  log.info("Demo seed data created (sample data only). Demo login password: Demo@123");
 }
 private User user(String name,String email,String mobile,Role role,String district,String village){
  User u=new User();u.setName(name);u.setEmail(email);u.setMobile(mobile);u.setRole(role);
  u.setDistrict(district);u.setVillage(village);u.setPreferredLanguage("Hindi");
  u.setPasswordHash(encoder.encode("Demo@123"));u.setPhoneVerified(true);
  return users.save(u);}
 private void listing(User f,String crop,String qty,String price,String quality,String moisture,String district){
  CropListing l=new CropListing();l.setFarmer(f);l.setCropName(crop);
  l.setQuantityQuintals(new BigDecimal(qty));l.setExpectedPricePerQuintal(new BigDecimal(price));
  l.setQualityNotes(quality);l.setMoisturePercent(new BigDecimal(moisture));l.setDistrict(district);
  l.setAvailableFrom(LocalDate.now().plusDays(3));l.setStatus(ListingStatus.AVAILABLE);listings.save(l);}
 private void requirement(User b,String crop,String qty,String price,String district){
  BuyerRequirement r=new BuyerRequirement();r.setBuyer(b);r.setCropName(crop);
  r.setRequiredQuantityQuintals(new BigDecimal(qty));r.setTargetPricePerQuintal(new BigDecimal(price));
  r.setDeliveryDistrict(district);r.setRequiredBy(LocalDate.now().plusDays(10));
  r.setStatus(RequirementStatus.OPEN);requirements.save(r);}
 private void mandiPrice(String crop,String mandiName,String district,String state,String min,String max,String modal){
  MandiPrice m=new MandiPrice();m.setCropName(crop);m.setMandiName(mandiName);m.setDistrict(district);
  m.setState(state);m.setPriceDate(LocalDate.now());m.setMinPricePerQuintal(new BigDecimal(min));
  m.setMaxPricePerQuintal(new BigDecimal(max));m.setModalPricePerQuintal(new BigDecimal(modal));
  m.setSource("SAMPLE DATA (demo) - not live Agmarknet price");m.setSample(true);mandi.save(m);}
 private void expense(CropSeason s,ExpenseCategory cat,String amount,String note){
  Expense e=new Expense();e.setCropSeason(s);e.setCategory(cat);
  e.setAmount(new BigDecimal(amount));e.setExpenseDate(LocalDate.now().minusDays(30));e.setNote(note);
  expenses.save(e);}
}
