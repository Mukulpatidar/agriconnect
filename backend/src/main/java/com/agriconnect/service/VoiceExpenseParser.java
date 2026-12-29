package com.agriconnect.service;
import com.agriconnect.dto.Dtos.VoiceParseResponse;
import com.agriconnect.entity.ExpenseCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;
/**
 * Parses a spoken/typed expense like "Aaj soybean ke liye 2000 rupaye ka khaad kharida".
 * PDF section 5.3: result must be confirmed by the farmer before saving - never auto-save.
 */
public final class VoiceExpenseParser {
 private VoiceExpenseParser(){}
 private static final Map<String,ExpenseCategory> KEYWORDS=Map.ofEntries(
  Map.entry("khaad",ExpenseCategory.FERTILIZER),Map.entry("fertilizer",ExpenseCategory.FERTILIZER),
  Map.entry("urea",ExpenseCategory.FERTILIZER),Map.entry("dap",ExpenseCategory.FERTILIZER),
  Map.entry("beej",ExpenseCategory.SEEDS),Map.entry("seed",ExpenseCategory.SEEDS),
  Map.entry("dawai",ExpenseCategory.PESTICIDE),Map.entry("pesticide",ExpenseCategory.PESTICIDE),
  Map.entry("spray",ExpenseCategory.PESTICIDE),Map.entry("majdoor",ExpenseCategory.LABOUR),
  Map.entry("labour",ExpenseCategory.LABOUR),Map.entry("labor",ExpenseCategory.LABOUR),
  Map.entry("sinchai",ExpenseCategory.IRRIGATION),Map.entry("pani",ExpenseCategory.IRRIGATION),
  Map.entry("katai",ExpenseCategory.HARVESTING),Map.entry("harvest",ExpenseCategory.HARVESTING),
  Map.entry("transport",ExpenseCategory.TRANSPORT),Map.entry("tractor",ExpenseCategory.LAND_PREPARATION),
  Map.entry("jutai",ExpenseCategory.LAND_PREPARATION));
 private static final List<String> CROPS=List.of("soybean","wheat","gehu","garlic","lahsun","onion","pyaz",
  "maize","makka","paddy","dhan","cotton","kapas","mustard","sarso","chana","tur","moong","groundnut","moongphali");
 public static VoiceParseResponse parse(String transcript){
  String t=transcript.toLowerCase(Locale.ROOT);
  BigDecimal amount=null;
  Matcher m=Pattern.compile("(\\d[\\d,]*)(?:\\s*(?:rupaye|rupees|rs|\\u20B9))?").matcher(t);
  if(m.find()) amount=new BigDecimal(m.group(1).replace(",",""));
  ExpenseCategory category=ExpenseCategory.OTHER;
  for(var e:KEYWORDS.entrySet()) if(t.contains(e.getKey())){category=e.getValue();break;}
  String crop=CROPS.stream().filter(t::contains).findFirst().orElse(null);
  LocalDate date=t.contains("kal")&&!t.contains("aaj")?LocalDate.now().minusDays(1):LocalDate.now();
  return new VoiceParseResponse(transcript,crop,category,amount,date,true,
   "Please confirm or correct these details before saving");}
}
