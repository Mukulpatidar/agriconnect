package com.agriconnect.service;
import com.agriconnect.entity.ExpenseCategory;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class VoiceExpenseParserTest {
 @Test void parsesHindiExpense(){
  var r=VoiceExpenseParser.parse("Aaj soybean ke liye 2000 rupaye ka khaad kharida");
  assertEquals("soybean",r.cropName());
  assertEquals(ExpenseCategory.FERTILIZER,r.category());
  assertEquals(new BigDecimal("2000"),r.amount());
  assertTrue(r.requiresConfirmation());}
 @Test void unknownCategoryFallsBackToOther(){
  var r=VoiceExpenseParser.parse("500 rupaye kharcha hua");
  assertEquals(ExpenseCategory.OTHER,r.category());}
 @Test void parsesDevanagariDigitsAndHindiCategoryAndCrop(){
  var r=VoiceExpenseParser.parse("आज सोयाबीन के लिए २००० रुपये का खाद खरीदा");
  assertEquals("soybean",r.cropName());
  assertEquals(ExpenseCategory.FERTILIZER,r.category());
  assertEquals(new BigDecimal("2000"),r.amount());
  assertTrue(r.requiresConfirmation());
 }
}
