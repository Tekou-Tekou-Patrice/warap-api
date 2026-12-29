package com.app.KwataJob;

import com.app.KwataJob.Entity.CommissionAmbassadeur;
import com.app.KwataJob.Util.TextCompressionUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextCompressionUtilsTests {
    @Test
    void decompressesLegacyUnprefixedCompressedText() {
        assertEquals("CAM", TextCompressionUtils.decompress("eNpzdvQFAAGbANI="));
    }

    @Test
    void keepsProductNameVisibleInAmbassadorCommissionHistory() {
        CommissionAmbassadeur commission = new CommissionAmbassadeur();
        commission.setSourceTitre("eNpzdvQFAAGbANI=");

        commission.decompressSourceTitle();

        assertEquals("CAM", commission.getSourceTitre());
    }

    @Test
    void keepsPlainTextUnchanged() {
        assertEquals("Table en bois", TextCompressionUtils.decompress("Table en bois"));
    }
}
