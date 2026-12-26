package com.umkt.ucopy.ui.whatsnew

import androidx.annotation.StringRes
import com.umkt.ucopy.R

enum class WhatsNewKind { NEW, LOOK, BETTER, FIX }

class WhatsNewItem(@StringRes val title: Int, @StringRes val body: Int)

class WhatsNewSection(
    val kind: WhatsNewKind,
    @StringRes val label: Int,
    val items: List<WhatsNewItem>
)

val whatsNewSections = listOf(
    WhatsNewSection(
        WhatsNewKind.NEW,
        R.string.wn_sec_new,
        listOf(
        WhatsNewItem(R.string.wn_scan_t, R.string.wn_scan_d),
        WhatsNewItem(R.string.wn_vault_t, R.string.wn_vault_d),
        WhatsNewItem(R.string.wn_crypt_t, R.string.wn_crypt_d),
        WhatsNewItem(R.string.wn_tables_t, R.string.wn_tables_d),
        WhatsNewItem(R.string.wn_code_t, R.string.wn_code_d),
        WhatsNewItem(R.string.wn_math_t, R.string.wn_math_d),
        WhatsNewItem(R.string.wn_marks_t, R.string.wn_marks_d),
        WhatsNewItem(R.string.wn_colors_t, R.string.wn_colors_d),
        WhatsNewItem(R.string.wn_insert_t, R.string.wn_insert_d),
        WhatsNewItem(R.string.wn_modes_t, R.string.wn_modes_d),
        WhatsNewItem(R.string.wn_search_t, R.string.wn_search_d),
        WhatsNewItem(R.string.wn_pilot_t, R.string.wn_pilot_d)
        )
    ),
    WhatsNewSection(
        WhatsNewKind.LOOK,
        R.string.wn_sec_look,
        listOf(
        WhatsNewItem(R.string.wn_expressive_t, R.string.wn_expressive_d),
        WhatsNewItem(R.string.wn_logo_t, R.string.wn_logo_d)
        )
    ),
    WhatsNewSection(
        WhatsNewKind.BETTER,
        R.string.wn_sec_better,
        listOf(
        WhatsNewItem(R.string.wn_bignotes_t, R.string.wn_bignotes_d),
        WhatsNewItem(R.string.wn_bg_t, R.string.wn_bg_d),
        WhatsNewItem(R.string.wn_reader_t, R.string.wn_reader_d)
        )
    ),
    WhatsNewSection(
        WhatsNewKind.FIX,
        R.string.wn_sec_fix,
        listOf(
        WhatsNewItem(R.string.wn_fixtables_t, R.string.wn_fixtables_d),
        WhatsNewItem(R.string.wn_fixhtml_t, R.string.wn_fixhtml_d),
        WhatsNewItem(R.string.wn_fixopen_t, R.string.wn_fixopen_d),
        WhatsNewItem(R.string.wn_fixstrike_t, R.string.wn_fixstrike_d),
        WhatsNewItem(R.string.wn_fiximport_t, R.string.wn_fiximport_d)
        )
    )
)
