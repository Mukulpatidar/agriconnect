package com.agriconnect.service;
import com.agriconnect.entity.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
/** Rule-based matching (PDF section 3.3). Explainable score, no AI. Max 100. */
public final class MatchingScorer {
 private MatchingScorer(){}
 public record Scored(int score,List<String> reasons){}
 public static Scored score(CropListing l,BuyerRequirement r){
  int score=0; List<String> reasons=new ArrayList<>();
  if(l.getCropName().equalsIgnoreCase(r.getCropName())){score+=40;reasons.add("Same crop: "+l.getCropName());}
  else return new Scored(0,List.of("Different crop"));
  BigDecimal have=l.getQuantityQuintals(), need=r.getRequiredQuantityQuintals();
  if(have.compareTo(need)>=0){score+=25;reasons.add("Quantity covers requirement ("+have+" >= "+need+" quintals)");}
  else if(have.multiply(BigDecimal.valueOf(2)).compareTo(need)>=0){score+=12;reasons.add("Partial quantity available ("+have+" of "+need+" quintals)");}
  if(l.getDistrict().equalsIgnoreCase(r.getDeliveryDistrict())){score+=20;reasons.add("Same district: "+l.getDistrict());}
  if(l.getMoisturePercent()!=null && r.getMaxMoisturePercent()!=null
     && l.getMoisturePercent().compareTo(r.getMaxMoisturePercent())<=0){
   score+=10;reasons.add("Moisture within buyer limit");}
  if(l.getAvailableFrom()!=null && r.getRequiredBy()!=null
     && !l.getAvailableFrom().isAfter(r.getRequiredBy())){
   score+=5;reasons.add("Available before buyer required date");}
  return new Scored(Math.min(score,100),reasons);}
}
