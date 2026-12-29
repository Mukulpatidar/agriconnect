package com.agriconnect.service;

import com.agriconnect.dto.Dtos.VoiceParseResponse;
import com.agriconnect.entity.ExpenseCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;

public final class VoiceExpenseParser {
 private VoiceExpenseParser(){}

 private static final Map<String,ExpenseCategory> KEYWORDS=Map.ofEntries(
  Map.entry("khaad",ExpenseCategory.FERTILIZER),Map.entry("खाद",ExpenseCategory.FERTILIZER),
  Map.entry("fertilizer",ExpenseCategory.FERTILIZER),Map.entry("उर्वरक",ExpenseCategory.FERTILIZER),
  Map.entry("urea",ExpenseCategory.FERTILIZER),Map.entry("यूरिया",ExpenseCategory.FERTILIZER),
  Map.entry("dap",ExpenseCategory.FERTILIZER),Map.entry("डीएपी",ExpenseCategory.FERTILIZER),
  Map.entry("beej",ExpenseCategory.SEEDS),Map.entry("बीज",ExpenseCategory.SEEDS),
  Map.entry("seed",ExpenseCategory.SEEDS),Map.entry("dawai",ExpenseCategory.PESTICIDE),
  Map.entry("दवाई",ExpenseCategory.PESTICIDE),Map.entry("कीटनाशक",ExpenseCategory.PESTICIDE),
  Map.entry("pesticide",ExpenseCategory.PESTICIDE),Map.entry("spray",ExpenseCategory.PESTICIDE),
  Map.entry("स्प्रे",ExpenseCategory.PESTICIDE),Map.entry("majdoor",ExpenseCategory.LABOUR),
  Map.entry("मजदूर",ExpenseCategory.LABOUR),Map.entry("मजदूरी",ExpenseCategory.LABOUR),
  Map.entry("labour",ExpenseCategory.LABOUR),Map.entry("labor",ExpenseCategory.LABOUR),
  Map.entry("sinchai",ExpenseCategory.IRRIGATION),Map.entry("सिंचाई",ExpenseCategory.IRRIGATION),
  Map.entry("pani",ExpenseCategory.IRRIGATION),Map.entry("पानी",ExpenseCategory.IRRIGATION),
  Map.entry("katai",ExpenseCategory.HARVESTING),Map.entry("कटाई",ExpenseCategory.HARVESTING),
  Map.entry("harvest",ExpenseCategory.HARVESTING),Map.entry("transport",ExpenseCategory.TRANSPORT),
  Map.entry("परिवहन",ExpenseCategory.TRANSPORT),Map.entry("ट्रांसपोर्ट",ExpenseCategory.TRANSPORT),
  Map.entry("tractor",ExpenseCategory.LAND_PREPARATION),Map.entry("ट्रैक्टर",ExpenseCategory.LAND_PREPARATION),
  Map.entry("jutai",ExpenseCategory.LAND_PREPARATION),Map.entry("जुताई",ExpenseCategory.LAND_PREPARATION));

 private static final Map<String,String> CROPS=Map.ofEntries(
  Map.entry("soybean","soybean"),Map.entry("सोयाबीन","soybean"),
  Map.entry("wheat","wheat"),Map.entry("gehu","wheat"),Map.entry("गेहूँ","wheat"),Map.entry("गेहूं","wheat"),
  Map.entry("garlic","garlic"),Map.entry("lahsun","garlic"),Map.entry("लहसुन","garlic"),
  Map.entry("onion","onion"),Map.entry("pyaz","onion"),Map.entry("प्याज","onion"),
  Map.entry("maize","maize"),Map.entry("makka","maize"),Map.entry("मक्का","maize"),
  Map.entry("paddy","paddy"),Map.entry("dhan","paddy"),Map.entry("धान","paddy"),
  Map.entry("cotton","cotton"),Map.entry("kapas","cotton"),Map.entry("कपास","cotton"),
  Map.entry("mustard","mustard"),Map.entry("sarso","mustard"),Map.entry("सरसों","mustard"),
  Map.entry("chana","chana"),Map.entry("चना","chana"),Map.entry("tur","tur"),Map.entry("तुअर","tur"),
  Map.entry("moong","moong"),Map.entry("मूंग","moong"),Map.entry("groundnut","groundnut"),
  Map.entry("moongphali","groundnut"),Map.entry("मूंगफली","groundnut"));

 public static VoiceParseResponse parse(String transcript){
  String text=transcript.toLowerCase(Locale.ROOT);
  String normalizedDigits=normalizeDigits(text);
  BigDecimal amount=null;
  Matcher amountMatcher=Pattern.compile("(\\d[\\d,]*)(?:\\s*(?:rupaye|rupees|rs|₹|रुपये|रुपए|रु))?")
    .matcher(normalizedDigits);
  if(amountMatcher.find()){
   amount=new BigDecimal(amountMatcher.group(1).replace(",",""));
  }
  ExpenseCategory category=ExpenseCategory.OTHER;
  for(var keyword:KEYWORDS.entrySet()){
   if(text.contains(keyword.getKey())){
    category=keyword.getValue();
    break;
   }
  }
  String cropName=CROPS.entrySet().stream().filter(entry->text.contains(entry.getKey()))
    .map(Map.Entry::getValue).findFirst().orElse(null);
  boolean yesterday=text.contains("कल")||(text.contains("kal")&&!text.contains("aaj"));
  LocalDate date=yesterday?LocalDate.now().minusDays(1):LocalDate.now();
  return new VoiceParseResponse(transcript,cropName,category,amount,date,true,
    "Please confirm or correct these details before saving");
 }

 private static String normalizeDigits(String text){
  StringBuilder normalized=new StringBuilder(text.length());
  for(int index=0;index<text.length();index++){
   char character=text.charAt(index);
   int digit=Character.digit(character,10);
   if(digit>=0) normalized.append(digit);
   else normalized.append(character);
  }
  return normalized.toString();
 }
}
