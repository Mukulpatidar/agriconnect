package com.agriconnect.service;
import com.agriconnect.entity.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class MatchingScorerTest {
 private CropListing listing(String crop,String qty,String district){
  CropListing l=new CropListing();l.setCropName(crop);
  l.setQuantityQuintals(new BigDecimal(qty));l.setDistrict(district);
  l.setMoisturePercent(new BigDecimal("10"));l.setAvailableFrom(LocalDate.now());return l;}
 private BuyerRequirement req(String crop,String qty,String district){
  BuyerRequirement r=new BuyerRequirement();r.setCropName(crop);
  r.setRequiredQuantityQuintals(new BigDecimal(qty));r.setDeliveryDistrict(district);
  r.setMaxMoisturePercent(new BigDecimal("12"));r.setRequiredBy(LocalDate.now().plusDays(5));return r;}
 @Test void perfectMatchScoresHigh(){
  var s=MatchingScorer.score(listing("Soybean","60","Indore"),req("Soybean","50","Indore"));
  assertEquals(100,s.score()); assertFalse(s.reasons().isEmpty());}
 @Test void differentCropScoresZero(){
  assertEquals(0,MatchingScorer.score(listing("Wheat","60","Indore"),req("Soybean","50","Indore")).score());}
 @Test void partialQuantityScoresLess(){
  int full=MatchingScorer.score(listing("Soybean","60","Indore"),req("Soybean","50","Indore")).score();
  int partial=MatchingScorer.score(listing("Soybean","30","Indore"),req("Soybean","50","Indore")).score();
  assertTrue(partial<full);}
}
