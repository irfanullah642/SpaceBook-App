package pk.wantuch.spacebook.ui.practice.testprep

// Government policy syllabus structure
data class GovtSyllabus(
    val summary: String,
    val subjects: List<String>,
    val link: String
)

val GOVT_SYLLABUS_MAP = mapOf(
    "pst" to GovtSyllabus(
        summary = "English: 25% | General Science: 25% | Maths: 20% | Urdu & Islamiyat: 20% | Social Studies: 10%",
        subjects = listOf("English", "General Science", "Mathematics", "Urdu", "Islamiyat", "Social Studies"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "ct" to GovtSyllabus(
        summary = "General Science: 25% | Maths: 25% | English: 20% | Social Studies & Pak: 15% | Islamiyat: 15%",
        subjects = listOf("General Science", "Mathematics", "English", "Social Studies", "Islamiyat"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "sst-bio" to GovtSyllabus(
        summary = "Biology: 40% | Chemistry: 40% | General Science: 12% | English: 8%",
        subjects = listOf("Biology", "Chemistry", "General Science", "English"),
        link = "https://www.kppsc.gov.pk/public/assets/downloads/files/Syllabus_for_SST_General_Bio_Chemistry_Physics_Maths_Stat__IT_11082025.pdf"
    ),
    "sst-math" to GovtSyllabus(
        summary = "Maths & Statistics: 40% | Physics: 40% | General Science: 12% | English: 8%",
        subjects = listOf("Mathematics", "Physics", "General Science", "English"),
        link = "https://www.kppsc.gov.pk/public/assets/downloads/files/Syllabus_for_SST_General_Bio_Chemistry_Physics_Maths_Stat__IT_11082025.pdf"
    ),
    "sst-gen" to GovtSyllabus(
        summary = "English: 35% | Pak Studies: 25% | History/Geography: 20% | Islamiyat: 10% | Urdu: 10%",
        subjects = listOf("English", "Pakistan Studies", "Social Studies", "Islamiyat", "Urdu"),
        link = "https://www.kppsc.gov.pk/public/assets/downloads/files/Syllabus_for_SST_General_Bio_Chemistry_Physics_Maths_Stat__IT_11082025.pdf"
    ),
    "pet" to GovtSyllabus(
        summary = "HPE: 50% | Human Body Biology & Science: 25% | English: 25%",
        subjects = listOf("HPE", "Biology", "General Science", "English"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "dm" to GovtSyllabus(
        summary = "Drawing & Art: 40% | Geometry/Maths: 20% | English: 20% | Science: 20%",
        subjects = listOf("Drawing", "Mathematics", "English", "General Science"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "tt" to GovtSyllabus(
        summary = "Quran: 35% | Islamiyat: 35% | Urdu: 15% | Arabic: 15%",
        subjects = listOf("Quran", "Islamiyat", "Urdu", "Arabic"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "at" to GovtSyllabus(
        summary = "Arabic: 40% | Quran: 40% | Islamiyat: 20%",
        subjects = listOf("Arabic", "Quran", "Islamiyat"),
        link = "https://etea.edu.pk/download_section/Syllabus-or-Pa1564993055.pdf"
    ),
    "lecturer" to GovtSyllabus(
        summary = "Subject Mastery: 80% | English & Pedagogy: 20%",
        subjects = listOf("Physics", "Chemistry", "Biology", "Mathematics", "English"),
        link = "https://www.kppsc.gov.pk/syllabus"
    )
)
