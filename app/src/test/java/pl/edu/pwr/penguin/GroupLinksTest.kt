package pl.edu.pwr.penguin

import org.junit.Assert.*
import org.junit.Test
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter

class GroupLinksTest {
 @Test fun normalizesManualAndHttpsInvitation(){
  assertEquals("ABCD2345EFGH",GroupLinks.normalize("abcd-2345-efgh"))
  assertEquals("ABCD2345EFGH",GroupLinks.normalize("https://pingwinek-c547c.web.app/dolacz#ABCD2345EFGH"))
  assertEquals("ABCD2345EFGH",GroupLinks.normalize("pingwinek://dolacz?code=ABCD2345EFGH"))
 }
 @Test fun rejectsOtherHostsPathsAndAmbiguousCharacters(){
  listOf("https://evil.example/dolacz#ABCD2345EFGH","https://pingwinek-c547c.web.app.evil.example/dolacz#ABCD2345EFGH","https://pingwinek-c547c.web.app/other#ABCD2345EFGH","http://pingwinek-c547c.web.app/dolacz#ABCD2345EFGH","ABCD2345EFG0","invalid").forEach{assertNull(GroupLinks.normalize(it))}
 }
 @Test fun generatesValidDistinctCodes(){val codes=(1..100).map{GroupLinks.randomCode()};assertEquals(100,codes.toSet().size);assertTrue(codes.all{GroupLinks.normalize(it)==it});assertEquals(64,GroupLinks.hash(codes.first()).length)}
 @Test fun qrDecodesToSameHttpsInvitation(){
  val url=GroupLinks.url("ABCD2345EFGH")
  val matrix=QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,600,600,mapOf(EncodeHintType.MARGIN to 3))
  val pixels=IntArray(360000){i->if(matrix[i%600,i/600]) 0xff000000.toInt() else 0xffffffff.toInt()}
  val result=MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(600,600,pixels))))
  assertEquals(url,result.text)
 }
}
