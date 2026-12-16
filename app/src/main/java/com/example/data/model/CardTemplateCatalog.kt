package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class CardCatalogGroup(val id: String, val label: String) {
    ALL("all", "All"),
    BANK_UTAMA("bank_utama", "Major Banks"),
    BANK_DIGITAL("bank_digital", "Digital Banks"),
    EWALLET("ewallet", "E-Wallet"),
    PAYLATER("paylater", "PayLater"),
    BANK_LAIN("bank_lain", "Other Banks")
}

data class CardTemplate(
    val id: String,
    val bank: String,
    val product: String,
    val walletType: WalletType,
    val group: CardCatalogGroup,
    @DrawableRes val drawableRes: Int
) {
    val displayTitle: String
        get() = if (product.startsWith(bank, ignoreCase = true)) product else "$bank $product"
}

object CardTemplateCatalog {
    val templates: List<CardTemplate> = listOf(
        // Major Banks (20)
        CardTemplate("bca_everyday", "BCA", "Everyday Card", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bca_bca_everyday_card),
        CardTemplate("bca_platinum", "BCA", "Platinum Mastercard", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bca_platinum_mastercard),
        CardTemplate("mandiri_livin_everyday", "Mandiri", "Livin' Everyday", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_mandiri_mandiri_livin_everyday),
        CardTemplate("mandiri_visa_platinum", "Mandiri", "Visa Platinum", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_mandiri_visa_platinum_2026),
        CardTemplate("bri_britama", "BRI", "BritAma Debit", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bri_britama_mastercard),
        CardTemplate("bri_platinum", "BRI", "Platinum Mastercard", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bri_platinum_mastercard),
        CardTemplate("bni_debit_gold", "BNI", "Debit Gold Mastercard", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bni_debit_gold_mastercard),
        CardTemplate("bni_visa_platinum", "BNI", "Visa Platinum", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bni_bni_visa_platinum),
        CardTemplate("cimb_octo_debit", "CIMB Niaga", "Octo Debit", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_cimb_octo_debit),
        CardTemplate("cimb_platinum", "CIMB Niaga", "Platinum Mastercard", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_cimb_platinum_mastercard),
        CardTemplate("permata_me_debit", "Permata", "ME Visa Debit Plus", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_permata_me_debit),
        CardTemplate("permata_me_credit", "Permata", "ME Credit", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_permata_me_credit),
        CardTemplate("danamon_debit", "Danamon", "Debit Mastercard", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_danamon_debit_mastercard),
        CardTemplate("danamon_jcb_precious", "Danamon", "JCB Precious", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_danamon_jcb_precious),
        CardTemplate("btn_debit_gpn", "BTN", "Debit GPN", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_btn_debit_gpn),
        CardTemplate("btn_platinum_visa", "BTN", "BRI BTN Platinum Visa", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_btn_bri_btn_platinum_visa_credit),
        CardTemplate("bsi_debit_gold", "BSI", "Debit Visa Gold", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bsi_debit_visa_gold),
        CardTemplate("bsi_hasanah_gold", "BSI", "Hasanah Gold Mastercard", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_bsi_hasanah_gold),
        CardTemplate("mega_debit_platinum", "Mega", "Debit Platinum", WalletType.DEBIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_mega_visa_platinum_debit),
        CardTemplate("mega_platinum_visa", "Mega", "Platinum Visa", WalletType.CREDIT, CardCatalogGroup.BANK_UTAMA, R.drawable.card_art_mega_platinum),

        // Other Banks (4)
        CardTemplate("ocbc_nyala_debit", "OCBC", "Nyala Global Debit", WalletType.DEBIT, CardCatalogGroup.BANK_LAIN, R.drawable.card_art_ocbc_nyala_debit),
        CardTemplate("panin_debit", "PaninBank", "DebitPanin Mastercard", WalletType.DEBIT, CardCatalogGroup.BANK_LAIN, R.drawable.card_art_panin_debit_mastercard),
        CardTemplate("maybank_debit", "Maybank", "Debit Mastercard", WalletType.DEBIT, CardCatalogGroup.BANK_LAIN, R.drawable.card_art_maybank_debit_mastercard),
        CardTemplate("uob_one_debit", "UOB", "One Debit Visa", WalletType.DEBIT, CardCatalogGroup.BANK_LAIN, R.drawable.card_art_uob_one_debit),

        // E-Wallets (5)
        CardTemplate("gopay_wallet", "GoPay", "GoPay", WalletType.EWALLET, CardCatalogGroup.EWALLET, R.drawable.card_art_gopay_custom),
        CardTemplate("ovo_wallet", "OVO", "OVO", WalletType.EWALLET, CardCatalogGroup.EWALLET, R.drawable.card_art_ovo_custom),
        CardTemplate("dana_wallet", "DANA", "DANA", WalletType.EWALLET, CardCatalogGroup.EWALLET, R.drawable.card_art_dana_custom),
        CardTemplate("shopeepay_wallet", "ShopeePay", "ShopeePay", WalletType.EWALLET, CardCatalogGroup.EWALLET, R.drawable.card_art_shopeepay_custom),
        CardTemplate("linkaja_wallet", "LinkAja", "LinkAja", WalletType.EWALLET, CardCatalogGroup.EWALLET, R.drawable.card_art_linkaja_custom),

        // PayLater (3)
        CardTemplate("kredivo_paylater", "Kredivo", "Kredivo PayLater", WalletType.PAYLATER, CardCatalogGroup.PAYLATER, R.drawable.card_art_kredivo_custom),
        CardTemplate("spaylater", "Shopee", "SPayLater", WalletType.PAYLATER, CardCatalogGroup.PAYLATER, R.drawable.card_art_spaylater_custom),
        CardTemplate("gopay_later", "GoPay", "GoPay Later", WalletType.PAYLATER, CardCatalogGroup.PAYLATER, R.drawable.card_art_gopay_later_custom),

        // Digital Banks (4)
        CardTemplate("jago_debit", "Jago", "Jago Debit", WalletType.DEBIT, CardCatalogGroup.BANK_DIGITAL, R.drawable.card_art_jago_debit),
        CardTemplate("jenius_debit", "Jenius", "Jenius Debit", WalletType.DEBIT, CardCatalogGroup.BANK_DIGITAL, R.drawable.card_art_jenius_debit),
        CardTemplate("blu_debit", "blu", "bluDebit Card", WalletType.DEBIT, CardCatalogGroup.BANK_DIGITAL, R.drawable.card_art_blu_debit_regular),
        CardTemplate("seabank_debit", "SeaBank", "SeaBank Debit", WalletType.DEBIT, CardCatalogGroup.BANK_DIGITAL, R.drawable.card_art_seabank_debit)
    )

    private val byId = templates.associateBy { it.id }

    fun findById(id: String): CardTemplate? = byId[id]
}
