package com.example.kelyra.data.astrology

/**
 * Entitas Data Pengetahuan Lontar Kasepuhan & BaZi (Deterministik 100% Offline Tanpa AI).
 * Seluruh data disaring dari bias gender, fatalisme, dan toksisitas ekstrem.
 */
data class LontarEntity(
    val kode: String,
    val kategori: String, // hari, pasaran, weton_gabungan, neptu_total, watak_neptu_total, bintang_neptu, wiji_arah, pancasuda, tanggal, bulan_jawa, wuku, bintang, nabi, neptu_jodoh, jam_kelahiran, bazi_day_master, bazi_shio, bazi_wu_xing, bazi_ten_gods, bazi_pilar, bazi_istana_pasangan, lainnya
    val namaAsli: String,
    val sifatPositif: List<String> = emptyList(),
    val sifatNegatif: List<String> = emptyList(),
    val arahUntung: String? = null,
    val arahRawan: String? = null,
    val aturan: String? = null,
    val varian: List<LontarVarian> = emptyList()
)

data class LontarVarian(
    val sumber: String,
    val sifatPositif: List<String> = emptyList(),
    val sifatNegatif: List<String> = emptyList(),
    val arahUntung: String? = null,
    val arahRawan: String? = null
)

/**
 * Data Model BaZi Pilar Tunggal (Heavenly Stem + Earthly Branch)
 */
data class BaZiPillarData(
    val stemName: String,
    val stemElement: String,
    val stemYinYang: String,
    val branchName: String,
    val branchAnimal: String,
    val branchElement: String,
    val naYin: String = ""
)

/**
 * Data Hasil Kompilasi Lengkap BaZi (Four Pillars of Destiny)
 */
data class BaZiCalculatedData(
    val yearPillar: BaZiPillarData,
    val monthPillar: BaZiPillarData,
    val dayPillar: BaZiPillarData,
    val hourPillar: BaZiPillarData?,
    val dayMasterStem: String,
    val dayMasterElement: String,
    val dayMasterYinYang: String,
    val dayMasterArchetype: String,
    val dayMasterStrength: String, // "Kuat (Strong)", "Lemah (Weak)", "Seimbang"
    val spousePalaceBranch: String,
    val spousePalaceAnimal: String,
    val spousePalaceDynamic: String,
    val tenGodsDominance: String,
    val favourableElements: List<String>,
    val wealthCapacityDescription: String,
    val careerSectorsDescription: String
)

/**
 * Data Primer Lengkap hasil ekstraksi murni tanpa AI.
 * Menggabungkan Primbon Lontar Kasepuhan (Bobot 100) & BaZi 4 Pilar (Bobot 90).
 */
data class PrimaryDeterministicReading(
    val birthDate: String,
    val birthTime: String = "",
    val dino: String,
    val pasaran: String,
    val neptuDino: Int,
    val neptuPasaran: Int,
    val neptuTotal: Int,
    val dayNumber: Int,
    val monthNumber: Int,
    val yearNumber: Int,
    
    // ==========================================
    // 1. DATA KOMPILASI PRIMBON NUSANTARA (BOBOT 100)
    // ==========================================
    val hariEntity: LontarEntity?,
    val pasaranEntity: LontarEntity?,
    val wetonGabunganEntity: LontarEntity?,
    val neptuTotalEntity: LontarEntity?,
    val watakNeptuEntity: LontarEntity?,
    val bintangNeptuEntity: LontarEntity?,
    val wijiArahEntity: LontarEntity?,
    val pancasudaEntity: LontarEntity?,
    val tanggalEntity: LontarEntity?,
    val bulanJawaEntity: LontarEntity?,
    val wukuEntity: LontarEntity?,
    val bintangEntity: LontarEntity?,
    val nabiEntity: LontarEntity?,
    val jamKelahiranEntity: LontarEntity?,
    
    // Data Jodoh / Pasangan (jika ada input target)
    val targetBirthDate: String = "",
    val neptuJodohEntity: LontarEntity? = null,
    val neptuJodohBagi5Entity: LontarEntity? = null,
    val totalNeptuJodoh: Int = 0,
    
    // ==========================================
    // 2. DATA KOMPILASI BAZI 4 PILAR (BOBOT 90)
    // ==========================================
    val baziData: BaZiCalculatedData? = null,
    val baziProfile: KelyraAstrologyCalculator.BaZiProfile? = null,
    val dayMasterEntity: LontarEntity? = null,
    val shioTahunEntity: LontarEntity? = null,
    val baziWuXingEntity: LontarEntity? = null,
    val baziTenGodsEntity: LontarEntity? = null,
    val baziSpousePalaceEntity: LontarEntity? = null,
    val baziPillarTahunEntity: LontarEntity? = null,
    val baziPillarBulanEntity: LontarEntity? = null,
    val baziPillarHariEntity: LontarEntity? = null,
    val baziPillarJamEntity: LontarEntity? = null,
    
    // Ringkasan Agregasi Gabungan (Primbon + BaZi)
    val agregatSifatPositif: List<String> = emptyList(),
    val agregatSifatNegatif: List<String> = emptyList(),
    val agregatArahUntung: List<String> = emptyList(),
    val agregatArahRawan: List<String> = emptyList()
)

/**
 * Cetak Biru Lontar & Rajah Batin (Data Primer Tahap 1)
 */
data class ShadowTestResult(
    val consultationId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val primaryData: PrimaryDeterministicReading,
    val coreDiagnosis: String,
    val latentPotential: String,
    val shadowTraits: String,
    val careerWealthPath: String,
    val relationalDynamics: String,
    val existentialChallenge: String,
    val sacredActionBlueprint: List<String>
)
