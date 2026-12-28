package com.perumal.lifequest.service;

import com.perumal.lifequest.model.TnpscExamPaper;
import com.perumal.lifequest.model.TnpscMockTemplate;
import com.perumal.lifequest.model.TnpscQuestion;
import com.perumal.lifequest.repository.TnpscExamPaperRepository;
import com.perumal.lifequest.repository.TnpscMockTemplateRepository;
import com.perumal.lifequest.repository.TnpscQuestionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.*;

@Component
public class TnpscCatalogSeeder implements ApplicationRunner {

    private final TnpscQuestionRepository questionRepository;
    private final TnpscExamPaperRepository paperRepository;
    private final TnpscMockTemplateRepository templateRepository;
    private final TnpscQuestionSelectionService selectionService;

    public TnpscCatalogSeeder(TnpscQuestionRepository questionRepository,
                              TnpscExamPaperRepository paperRepository,
                              TnpscMockTemplateRepository templateRepository,
                              TnpscQuestionSelectionService selectionService) {
        this.questionRepository = questionRepository;
        this.paperRepository = paperRepository;
        this.templateRepository = templateRepository;
        this.selectionService = selectionService;
    }

    @PostConstruct
    public void ensureSeeded() {
        seedTemplates();
        seedVerifiedReferenceBank();
        seedPapers();
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureSeeded();
    }

    private void seedTemplates() {
        List<TnpscMockTemplate> templates = List.of(
                createTemplate("MOCK_GROUP_4", "TNPSC Group 4 Full Mock Test", "Official Group IV pattern: 200 Questions · 180 Minutes · 300 Marks (General Tamil/English 100 + General Studies 75 + Aptitude 25)", "GROUP_4", 200, 180,
                        Map.of("General Tamil / English", 100, "General Studies", 75, "Aptitude & Mental Ability", 25)),
                createTemplate("MOCK_GROUP_1", "TNPSC Group 1 Prelims Full Mock", "200-question Prelims mock covering General Studies & Aptitude", "GROUP_1", 200, 180,
                        Map.of("General Studies", 175, "Aptitude & Mental Ability", 25)),
                createTemplate("MOCK_GROUP_2", "TNPSC Group 2 Prelims Full Mock", "200-question Group II Prelims pattern", "GROUP_2", 200, 180,
                        Map.of("General Tamil / English", 100, "General Studies", 75, "Aptitude & Mental Ability", 25)),
                createTemplate("MOCK_GROUP_2A", "TNPSC Group 2A Prelims Full Mock", "200-question Group IIA Prelims pattern", "GROUP_2A", 200, 180,
                        Map.of("General Tamil / English", 100, "General Studies", 75, "Aptitude & Mental Ability", 25)),
                createTemplate("MOCK_OTHERS", "TNPSC Departmental & Technical Mock", "100-question General Studies & Aptitude practice mock", "OTHERS", 100, 90,
                        Map.of("General Studies", 75, "Aptitude & Mental Ability", 25))
        );
        for (TnpscMockTemplate t : templates) {
            if (templateRepository.findByTemplateCode(t.getTemplateCode()).isEmpty()) {
                templateRepository.save(t);
            }
        }
    }

    private TnpscMockTemplate createTemplate(String code, String title, String desc, String group, int count, int mins, Map<String, Integer> dist) {
        TnpscMockTemplate t = new TnpscMockTemplate();
        t.setTemplateCode(code);
        t.setTitle(title);
        t.setDescription(desc);
        t.setExamGroup(group);
        t.setQuestionCount(count);
        t.setDurationMinutes(mins);
        t.setSingleCorrect(true);
        t.setOptionsPerQuestion(4);
        t.setLanguagesAvailable(List.of("EN", "TA"));
        t.setSubjectDistribution(new LinkedHashMap<>(dist));
        return t;
    }

    private void seedVerifiedReferenceBank() {
        // Remove legacy synthetic modulo-10 repeating questions if present
        if (questionRepository.findByQuestionIdAndLanguage("TNPSC-G4-Q011", "EN").isPresent()) {
            questionRepository.deleteByQuestionIdStartingWith("TNPSC-G4-Q");
        }
        if (questionRepository.countByExamGroupAndQuestionOriginAndLanguage("GROUP_4", "VERIFIED_REFERENCE_QUESTION", "EN") >= 30) {
            return;
        }

        List<String[]> bank = List.of(
                // Indian Polity (5 distinct objectives)
                row("REF-POL-01", "General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance", "Fundamental Rights",
                        "Identify Fundamental Rights (Articles 12-35)", "FACTUAL", "EASY",
                        "Which Article of the Indian Constitution abolishes Untouchability and forbids its practice in any form?",
                        "Article 15", "Article 16", "Article 17", "Article 18", 2,
                        "Article 17 under Right to Equality abolishes 'Untouchability' and makes its practice a punishable offence.",
                        "இந்திய அரசியலமைப்பின் எந்த சரத்து தீண்டாமையை ஒழிக்கிறது?",
                        "சரத்து 15", "சரத்து 16", "சரத்து 17", "சரத்து 18", "சரத்து 17 தீண்டாமையை முற்றிலுமாக ஒழிக்கிறது."),
                row("REF-POL-02", "General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance", "Panchayati Raj",
                        "Describe 73rd Amendment and Panchayati Raj", "FACTUAL", "MEDIUM",
                        "Which Constitutional Amendment Act granted constitutional status to Panchayati Raj institutions in 1992?",
                        "42nd Amendment", "73rd Amendment", "74th Amendment", "86th Amendment", 1,
                        "The 73rd Constitutional Amendment Act, 1992 added Part IX and the 11th Schedule covering 29 functional items.",
                        "பஞ்சாயத்து ராஜ் அமைப்புகளுக்கு அரசியலமைப்பு அந்தஸ்து வழங்கிய திருத்தம் எது?",
                        "42-வது திருத்தம்", "73-வது திருத்தம்", "74-வது திருத்தம்", "86-வது திருத்தம்", "73-வது திருத்தம் 1992 பஞ்சாயத்து ராஜ் அமைப்புகளுக்கு அந்தஸ்து வழங்கியது."),
                row("REF-POL-03", "General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance", "Constitutional Writs",
                        "Distinguish writs under Article 32", "CONCEPTUAL", "MEDIUM",
                        "Which writ is issued by a higher court to a lower court or tribunal to prevent it from exceeding its jurisdiction?",
                        "Habeas Corpus", "Mandamus", "Prohibition", "Quo Warranto", 2,
                        "Prohibition ('to forbid') prevents a lower court or quasi-judicial body from exceeding its jurisdiction.",
                        "கீழ் நீதிமன்றம் தனது அதிகார வரம்பை மீறுவதை தடுக்க பிறப்பிக்கப்படும் பேராணை எது?",
                        "ஆட்கொணர்வு", "செயலுறுத்தும்", "தடைப் பேராணை (Prohibition)", "தகுதி வினவும்", "தடைப் பேராணை கீழ் நீதிமன்றங்கள் அதிகார வரம்பை மீறுவதை தடுக்கிறது."),
                row("REF-POL-04", "General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance", "Constitutional Bodies",
                        "Identify Finance Commission Article", "FACTUAL", "MEDIUM",
                        "Under which Article of the Indian Constitution does the President constitute the Finance Commission every five years?",
                        "Article 280", "Article 315", "Article 324", "Article 352", 0,
                        "Article 280 provides for the Finance Commission to recommend tax-revenue distribution between Union and States.",
                        "நிதி ஆணையம் எந்த சரத்தின் கீழ் அமைக்கப்படுகிறது?",
                        "சரத்து 280", "சரத்து 315", "சரத்து 324", "சரத்து 352", "சரத்து 280-ன் கீழ் குடியரசுத் தலைவர் நிதி ஆணையத்தை அமைக்கிறார்."),
                row("REF-POL-05", "General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance", "Amendment Procedure",
                        "Explain Article 368 constitutional amendment", "CONCEPTUAL", "HARD",
                        "Which part and article of the Indian Constitution deal with the power of Parliament to amend the Constitution?",
                        "Part XVIII, Article 356", "Part XX, Article 368", "Part XV, Article 324", "Part XIV, Article 312", 1,
                        "Part XX containing Article 368 specifies the procedure for amending the Indian Constitution.",
                        "அரசியலமைப்பு திருத்த நடைமுறை எந்தப் பகுதி மற்றும் சரத்தில் குறிப்பிடப்பட்டுள்ளது?",
                        "பகுதி XVIII, சரத்து 356", "பகுதி XX, சரத்து 368", "பகுதி XV, சரத்து 324", "பகுதி XIV, சரத்து 312", "பகுதி XX சரத்து 368 அரசியலமைப்பு திருத்த நடைமுறையைக் கூறுகிறது."),

                // Indus Valley Civilization (5 distinct learning objectives)
                row("REF-IVC-01", "General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization", "Discovery & Excavation",
                        "Identify archaeologists who excavated Harappa and Mohenjo-daro", "FACTUAL", "EASY",
                        "Who led the 1921 excavation of Harappa that first established the existence of the Indus Valley Civilization?",
                        "R.D. Banerji", "Daya Ram Sahni", "S.R. Rao", "B.B. Lal", 1,
                        "Daya Ram Sahni excavated Harappa in 1921, followed by R.D. Banerji at Mohenjo-daro in 1922.",
                        "1921-ல் ஹரப்பா அகழ்வாய்வை மேற்கொண்ட தொல்லியலாளர் யார்?",
                        "ஆர்.டி. பானர்ஜி", "தயாராம் சஹானி", "எஸ்.ஆர். ராவ்", "பி.பி. லால்", "1921-ல் தயாராம் சஹானி ஹரப்பாவை அகழ்வாய்வு செய்தார்."),
                row("REF-IVC-02", "General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization", "Major Sites",
                        "Locate Harappan dockyard site Lothal", "FACTUAL", "EASY",
                        "Which Indus Valley site in Gujarat is famous for its brick-built tidal dockyard?",
                        "Kalibangan", "Lothal", "Banawali", "Ropar", 1,
                        "Lothal on the Bhogava river in Gujarat had a planned tidal dockyard facilitating maritime trade with Mesopotamia.",
                        "குஜராத்தில் கப்பல் கட்டும் தளம் (Dockyard) கண்டெடுக்கப்பட்ட சிந்து சமவெளி நகரம் எது?",
                        "காளிபங்கன்", "லோத்தல்", "பனவாலி", "ரோபார்", "லோத்தல் நகரத்தில் செங்கற்களால் ஆன கப்பல் கட்டும் தளம் கண்டெடுக்கப்பட்டது."),
                row("REF-IVC-03", "General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization", "Town Planning",
                        "Explain citadel and lower town layout", "CONCEPTUAL", "MEDIUM",
                        "In Harappan town planning, how were major cities like Mohenjo-daro typically divided?",
                        "Into circular concentric rings", "Into a raised western Citadel and a larger eastern Lower Town", "Into four equal caste quarters", "Into riverside wooden forts only", 1,
                        "Harappan cities typically featured a fortified elevated Citadel on the west and a grid-planned residential Lower Town on the east.",
                        "சிந்து சமவெளி நகர அமைப்பு பொதுவாக எவ்வாறு பிரிக்கப்பட்டிருந்தது?",
                        "வட்ட வடிவ பகுதிகள்", "மேற்கு கோட்டைப் பகுதி மற்றும் கிழக்கு தாழ் நகரம்", "நான்கு சம பிரிவுகள்", "மரக் கோட்டைகள் மட்டும்", "மேற்குப் பகுதியில் கோட்டையும் கிழக்குப் பகுதியில் கீழ் நகரமும் அமைந்திருந்தன."),
                row("REF-IVC-04", "General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization", "Drainage & Sanitation",
                        "Describe Harappan covered street drainage", "CONCEPTUAL", "MEDIUM",
                        "What distinctive sanitation feature connected individual Harappan houses to main street drains?",
                        "Open earthen trenches", "Covered baked-brick drains with inspection manholes", "Bamboo aqueducts", "Underground iron pipes", 1,
                        "House drains emptied into covered street drains built with baked bricks and removable slabs for regular cleaning.",
                        "ஹரப்பா வீடுகளின் கழிவுநீர் எந்த அமைப்பு வழியாக தெரு கால்வாய்களில் இணைக்கப்பட்டது?",
                        "திறந்த மண் கால்வாய்கள்", "சுட்ட செங்கற்களால் மூடப்பட்ட கழிவுநீர் வடிகால் அமைப்பு", "மூங்கில் குழாய்கள்", "இரும்பு குழாய்கள்", "சுட்ட செங்கற்களால் மூடப்பட்ட வடிகால் மற்றும் சுத்தம் செய்யும் துளைகள் இருந்தன."),
                row("REF-IVC-05", "General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization", "Trade & Seals",
                        "Identify Harappan trade with Mesopotamia", "APPLICATION", "MEDIUM",
                        "Mesopotamian cuneiform records refer to trade with 'Meluhha'. Which region does Meluhha identify?",
                        "Ancient Egypt", "Indus Valley region", "Yellow River Valley", "Sri Lanka", 1,
                        "Mesopotamian inscriptions mention Meluhha, widely identified by historians as the Indus Valley Civilization.",
                        "மெசபடோமிய கல்வெட்டுகளில் 'மெலுஹா' (Meluhha) எனக் குறிப்பிடப்படும் பகுதி எது?",
                        "எகிப்து", "சிந்து சமவெளி பகுதி", "சீனா", "இலங்கை", "மெசபடோமிய குறிப்புகளில் சிந்து சமவெளி பகுதி 'மெலுஹா' என அழைக்கப்பட்டது."),

                // Ancient & Medieval History + INM + TN Heritage
                row("REF-HIS-01", "General Studies", "Unit IV: History & Culture of India", "Ancient & Medieval Indian History", "Mauryan Empire",
                        "Identify Ashoka's Dhamma rock edicts", "FACTUAL", "MEDIUM",
                        "Which ruler issued the Major Rock Edicts across the Indian subcontinent promoting Dhamma?",
                        "Chandragupta Maurya", "Ashoka", "Samudragupta", "Harshavardhana", 1,
                        "Emperor Ashoka inscribed Major and Minor Rock Edicts across his empire to spread Dhamma and moral governance.",
                        "தம்மத்தைப் பரப்ப பாறைக் கல்வெட்டுகளை வெளியிட்ட மௌரியப் பேரரசர் யார்?",
                        "சந்திரகுப்த மௌரியர்", "அசோகர்", "சமுத்திரகுப்தர்", "ஹர்ஷர்", "பேரரசர் அசோகர் தம்மத்தை பரப்ப பாறைக் கல்வெட்டுகளை அமைத்தார்."),
                row("REF-INM-01", "General Studies", "Unit VII: Indian National Movement", "Freedom Struggle & Tamil Nadu Leaders", "Gandhian Era",
                        "Sequence Vedaranyam Salt Satyagraha 1930", "FACTUAL", "EASY",
                        "Who led the historic 1930 Salt Satyagraha march from Tiruchirappalli to Vedaranyam in Tamil Nadu?",
                        "V.O. Chidambaram Pillai", "C. Rajagopalachari", "K. Kamaraj", "Subramania Siva", 1,
                        "C. Rajagopalachari led the Vedaranyam Salt Satyagraha in April 1930 simultaneously with Gandhi's Dandi March.",
                        "1930-ல் திருச்சியில் இருந்து வேதாரண்யம் வரை உப்பு சத்தியாகிரகப் பேரணியை நடத்தியவர் யார்?",
                        "வ.உ. சிதம்பரனார்", "சி. ராஜகோபாலாச்சாரி", "காமராஜர்", "சுப்பிரமணிய சிவா", "1930 ஏப்ரலில் ராஜாஜி வேதாரண்யம் உப்பு சத்தியாகிரகத்தை நடத்தினார்."),
                row("REF-TNH-01", "General Studies", "Unit VIII & IX: Tamil Nadu Heritage & Development", "History, Culture & Administration of Tamil Nadu", "Sangam Literature",
                        "Identify author of Tolkappiyam", "FACTUAL", "EASY",
                        "Who authored 'Tolkappiyam', the earliest extant Tamil grammatical treatise?",
                        "Thiruvalluvar", "Tolkappiyar", "Ilango Adigal", "Sattanar", 1,
                        "Tolkappiyam, divided into Ezhuthu, Sol, and Porul, was authored by Tolkappiyar.",
                        "தமிழில் கிடைத்துள்ள மிகப் பழமையான இலக்கண நூலான தொல்காப்பியத்தை இயற்றியவர் யார்?",
                        "திருவள்ளுவர்", "தொல்காப்பியர்", "இளங்கோவடிகள்", "சாத்தனார்", "தொல்காப்பியத்தை இயற்றியவர் தொல்காப்பியர் ஆவார்."),
                row("REF-TNH-02", "General Studies", "Unit VIII & IX: Tamil Nadu Heritage & Development", "History, Culture & Administration of Tamil Nadu", "Thirukkural",
                        "Recall structure of Thirukkural", "FACTUAL", "EASY",
                        "How many chapters (Adhikarams) are organized across the three sections of Thirukkural?",
                        "108", "133", "144", "120", 1,
                        "Thirukkural has 133 chapters of 10 couplets each: Aram (38), Porul (70), and Inbam (25).",
                        "திருக்குறளில் உள்ள மொத்த அதிகாரங்களின் எண்ணிக்கை எவ்வளவு?",
                        "108", "133", "144", "120", "திருக்குறளில் அறத்துப்பால் 38, பொருட்பால் 70, இன்பத்துப்பால் 25 என 133 அதிகாரங்கள் உள்ளன."),
                row("REF-TNH-03", "General Studies", "Unit VIII & IX: Tamil Nadu Heritage & Development", "History, Culture & Administration of Tamil Nadu", "TN Administration",
                        "Identify first CM of renamed Tamil Nadu 1969", "FACTUAL", "EASY",
                        "Who was the Chief Minister of Madras State when it was officially renamed Tamil Nadu in January 1969?",
                        "K. Kamaraj", "C.N. Annadurai", "M. Karunanidhi", "O.P. Ramaswamy", 1,
                        "C.N. Annadurai served as Chief Minister when Madras State was renamed Tamil Nadu on 14 January 1969.",
                        "1969-ல் மதராஸ் மாநிலம் தமிழ்நாடு எனப் பெயர் மாற்றப்பட்டபோது முதலமைச்சராக இருந்தவர் யார்?",
                        "காமராஜர்", "அறிஞர் அண்ணா", "கருணாநிதி", "ஓ.பி. ராமசாமி", "1969 ஜனவரி 14 அன்று அறிஞர் அண்ணா முதலமைச்சராக இருந்தார்."),

                // Geography, Economy & General Science
                row("REF-GEO-01", "General Studies", "Unit III: Geography of India", "Geography & Tamil Nadu Resources", "Tamil Nadu Rivers",
                        "Identify perennial river of Tamil Nadu", "FACTUAL", "EASY",
                        "Which river originating in the Pothigai Hills is known as the Perennial River of Tamil Nadu?",
                        "Vaigai", "Palar", "Tamirabarani", "Noyyal", 2,
                        "Tamirabarani receives rainfall from both Southwest and Northeast monsoons, making it perennial.",
                        "பொதிகை மலையில் உற்பத்தியாகி தமிழ்நாட்டின் வற்றாத ஜீவநதியாக அழைக்கப்படும் நதி எது?",
                        "வைகை", "பாலாறு", "தாமிரபரணி", "நொய்யல்", "தாமிரபரணி இரு பருவமழைகளாலும் நீர் பெற்று வற்றாமல் ஓடுகிறது."),
                row("REF-GEO-02", "General Studies", "Unit III: Geography of India", "Geography & Tamil Nadu Resources", "Monsoon Rainfall",
                        "Explain Northeast Monsoon significance in TN", "CONCEPTUAL", "MEDIUM",
                        "Which monsoon season brings the maximum share of annual rainfall to coastal Tamil Nadu?",
                        "Southwest Monsoon (June–September)", "Northeast Monsoon (October–December)", "Winter Western Disturbances", "Pre-monsoon convection only", 1,
                        "Tamil Nadu lies in the rain-shadow region of the Western Ghats during Southwest Monsoon and receives ~48% of its rain from the Northeast Monsoon.",
                        "தமிழ்நாட்டின் கடலோரப் பகுதிகளுக்கு அதிக மழைப்பொழிவைத் தரும் பருவக்காற்று எது?",
                        "தென்மேற்குப் பருவக்காற்று", "வடகிழக்குப் பருவக்காற்று (அக்–டிச)", "குளிர்கால மேற்கு இடையூறு", "கோடை வெப்பச்சலனம் மட்டும்", "வடகிழக்குப் பருவக்காற்று தமிழ்நாட்டிற்கு அதிக மழைப்பொழிவைத் தருகிறது."),
                row("REF-ECO-01", "General Studies", "Unit VI: Indian Economy", "Indian Economy & Five-Year Plans", "NITI Aayog",
                        "Trace NITI Aayog replacing Planning Commission", "FACTUAL", "EASY",
                        "Which policy think tank replaced the Planning Commission of India on 1 January 2015?",
                        "Finance Commission", "NITI Aayog", "Monetary Policy Committee", "SEBI", 1,
                        "NITI Aayog (National Institution for Transforming India) replaced the 65-year-old Planning Commission in 2015.",
                        "2015 ஜனவரி 1 அன்று இந்தியத் திட்டக் குழுவிற்குப் பதிலாக அமைக்கப்பட்ட அமைப்பு எது?",
                        "நிதி ஆணையம்", "நிதி ஆயோக் (NITI Aayog)", "பணவியல் கொள்கைக் குழு", "செபி", "2015 ஜனவரி 1 அன்று நிதி ஆயோக் உருவாக்கப்பட்டது."),
                row("REF-ECO-02", "General Studies", "Unit VI: Indian Economy", "Indian Economy & Five-Year Plans", "RBI Monetary Tools",
                        "Explain Repo Rate function", "CONCEPTUAL", "MEDIUM",
                        "What is the Repo Rate in Reserve Bank of India monetary policy?",
                        "Rate at which RBI borrows from commercial banks", "Rate at which RBI lends short-term funds to commercial banks against government securities", "Cash reserve ratio kept in gold", "Tax rate on bank profits", 1,
                        "Repo rate is the interest rate at which the RBI lends overnight/short-term funds to commercial banks against approved securities.",
                        "இந்திய ரிசர்வ் வங்கியின் ரெப்போ விகிதம் (Repo Rate) என்பது என்ன?",
                        "வங்கிகளிடம் RBI பெறும் கடன் வட்டி", "வங்கிகளுக்கு RBI வழங்கும் குறுகிய காலக் கடன் வட்டி விகிதம்", "தங்க கையிருப்பு விகிதம்", "வங்கி லாப வரி", "வணிக வங்கிகளுக்கு RBI வழங்கும் குறுகிய காலக் கடன் வட்டி விகிதம் ரெப்போ விகிதமாகும்."),
                row("REF-SCI-01", "General Studies", "Unit I: General Science", "Physics & Scientific Instruments", "SI Units",
                        "Identify SI unit of Electric Current", "FACTUAL", "EASY",
                        "What is the SI base unit used to measure electric current?",
                        "Volt", "Ohm", "Ampere", "Watt", 2,
                        "Ampere (A) is the SI base unit of electric current; Volt measures potential difference and Ohm measures resistance.",
                        "மின்னோட்டத்தை அளவிடப் பயன்படும் SI அடிப்படை அலகு எது?",
                        "வோல்ட்", "ஓம்", "ஆம்பியர்", "வாட்", "மின்னோட்டத்தின் SI அலகு ஆம்பியர் (A) ஆகும்."),
                row("REF-SCI-02", "General Studies", "Unit I: General Science", "Chemistry, Acids, Bases & Biology", "Vitamins & Deficiencies",
                        "Match Vitamin C with deficiency disease", "FACTUAL", "EASY",
                        "Deficiency of Ascorbic Acid (Vitamin C) in the human diet causes which disease?",
                        "Rickets", "Scurvy", "Beriberi", "Night Blindness", 1,
                        "Vitamin C deficiency leads to Scurvy (bleeding gums and impaired wound healing).",
                        "வைட்டமின் C (அஸ்கார்பிக் அமிலம்) குறைபாட்டால் ஏற்படும் நோய் எது?",
                        "ரிக்கெட்ஸ்", "ஸ்கர்வி", "பெரிபெரி", "மாலைக்கண் நோய்", "வைட்டமின் C குறைபாட்டால் ஸ்கர்வி நோய் ஏற்படுகிறது."),

                // Aptitude & Mental Ability (6 distinct real math/reasoning problems)
                row("REF-APT-01", "Aptitude and Mental Ability", "Quantitative Aptitude", "Simplification & Percentage", "Reverse Percentage",
                        "Calculate original value from percentage", "NUMERICAL", "EASY",
                        "If 20% of a number is 45, what is the value of the number?",
                        "180", "200", "225", "250", 2,
                        "Let the number be x. 0.20 * x = 45 => x = 45 / 0.20 = 225.",
                        "ஒரு எண்ணின் 20% என்பது 45 எனில், அந்த எண் யாது?",
                        "180", "200", "225", "250", "0.20 × x = 45 என்பதால் x = 45 / 0.20 = 225."),
                row("REF-APT-02", "Aptitude and Mental Ability", "Quantitative Aptitude", "HCF, LCM & Ratio and Proportion", "Compute HCF",
                        "Compute HCF of two integers", "NUMERICAL", "EASY",
                        "What is the Highest Common Factor (HCF) of 24, 36, and 60?",
                        "6", "12", "18", "24", 1,
                        "Prime factors: 24=2^3*3, 36=2^2*3^2, 60=2^2*3*5. Common factors: 2^2 * 3 = 12.",
                        "24, 36 மற்றும் 60 ஆகியவற்றின் மீப்பெரு பொது வகுத்தி (HCF) யாது?",
                        "6", "12", "18", "24", "24, 36, 60 ஆகிய மூன்று எண்களின் பொது வகுத்தி 12 ஆகும்."),
                row("REF-APT-03", "Aptitude and Mental Ability", "Quantitative Aptitude", "Simple & Compound Interest", "Simple Interest Calculation",
                        "Calculate Simple Interest using PRT/100", "NUMERICAL", "EASY",
                        "Find the Simple Interest on Rs. 5,000 at 8% per annum for 3 years.",
                        "Rs. 1,000", "Rs. 1,200", "Rs. 1,250", "Rs. 1,500", 1,
                        "SI = (P * R * T) / 100 = (5000 * 8 * 3) / 100 = Rs. 1,200.",
                        "ரூ. 5,000-க்கு ஆண்டுக்கு 8% வட்டி வீதத்தில் 3 ஆண்டுகளுக்குக் கிடைக்கும் தனிவட்டி எவ்வளவு?",
                        "ரூ. 1,000", "ரூ. 1,200", "ரூ. 1,250", "ரூ. 1,500", "SI = (5000 × 8 × 3) / 100 = ரூ. 1,200."),
                row("REF-APT-04", "Aptitude and Mental Ability", "Quantitative Aptitude", "Simple & Compound Interest", "Difference CI - SI",
                        "Calculate 2-year CI - SI difference", "NUMERICAL", "MEDIUM",
                        "What is the difference between Compound Interest and Simple Interest on Rs. 10,000 at 10% per annum for 2 years?",
                        "Rs. 50", "Rs. 100", "Rs. 150", "Rs. 200", 1,
                        "For 2 years, CI - SI = P * (R/100)^2 = 10000 * (10/100)^2 = 10000 * 0.01 = Rs. 100.",
                        "ரூ. 10,000-க்கு ஆண்டுக்கு 10% வட்டி வீதத்தில் 2 ஆண்டுகளில் கூட்டுவட்டிக்கும் தனிவட்டிக்கும் இடையிலான வித்தியாசம் என்ன?",
                        "ரூ. 50", "ரூ. 100", "ரூ. 150", "ரூ. 200", "2 ஆண்டு வித்தியாசம் = P(R/100)² = 10000 × (0.1)² = ரூ. 100."),
                row("REF-APT-05", "Aptitude and Mental Ability", "Quantitative Aptitude", "Area, Volume & Time and Work", "Combined Work Rate",
                        "Solve combined work rate problem", "NUMERICAL", "MEDIUM",
                        "A can complete a piece of work in 12 days and B can complete the same work in 24 days. In how many days will they complete it together?",
                        "6 days", "8 days", "9 days", "10 days", 1,
                        "Combined 1-day work = 1/12 + 1/24 = 3/24 = 1/8. Thus they finish together in 8 days.",
                        "A ஒரு வேலையை 12 நாட்களிலும் B அதே வேலையை 24 நாட்களிலும் முடிப்பார் எனில், இருவரும் சேர்ந்து அந்த வேலையை எத்தனை நாட்களில் முடிப்பார்கள்?",
                        "6 நாட்கள்", "8 நாட்கள்", "9 நாட்கள்", "10 நாட்கள்", "1/12 + 1/24 = 3/24 = 1/8. எனவே 8 நாட்களில் முடிப்பார்கள்."),
                row("REF-APT-06", "Aptitude and Mental Ability", "Logical Reasoning", "Puzzles, Number Series & Coding-Decoding", "Number Series Pattern",
                        "Identify alternating/difference number series", "LOGICAL_REASONING", "MEDIUM",
                        "Find the next term in the series: 3, 7, 15, 31, 63, ?",
                        "95", "115", "127", "131", 2,
                        "Each term follows (previous * 2) + 1: 63 * 2 + 1 = 127.",
                        "3, 7, 15, 31, 63, ? என்ற எண் தொடரின் அடுத்த எண் யாது?",
                        "95", "115", "127", "131", "ஒவ்வொரு எண்ணும் (முந்தைய எண் × 2) + 1 என்ற விதியில் உள்ளது: 63 × 2 + 1 = 127."),

                // General Tamil & General English (4 distinct language questions)
                row("REF-TAM-01", "General Tamil", "Part A: இலக்கணம் & இலக்கியம்", "Tamil Grammar & Literature", "பிரித்தெழுதுதல்",
                        "Identify correct word splitting (பிரித்தெழுதுதல்)", "FACTUAL", "EASY",
                        "'செந்தமிழ்' என்ற சொல்லைப் பிரித்து எழுதக் கிடைப்பது எது?",
                        "செம் + தமிழ்", "செம்மை + தமிழ்", "செந் + தமிழ்", "செது + தமிழ்", 1,
                        "பண்புப்பெயர் புணர்ச்சி விதிப்படி 'செம்மை + தமிழ்' என்பது 'செந்தமிழ்' எனப் புணரும்.",
                        "'செந்தமிழ்' என்ற சொல்லைப் பிரித்து எழுதக் கிடைப்பது எது?",
                        "செம் + தமிழ்", "செம்மை + தமிழ்", "செந் + தமிழ்", "செது + தமிழ்", "'செம்மை + தமிழ்' என்பதே சரியான பிரித்தெழுதும் வடிவம்."),
                row("REF-TAM-02", "General Tamil", "Part A: இலக்கணம் & இலக்கியம்", "Tamil Grammar & Literature", "தமிழறிஞர்கள்",
                        "Identify Bharathidasan's works", "FACTUAL", "EASY",
                        "'குடும்ப விளக்கு' என்ற நூலின் ஆசிரியர் யார்?",
                        "பாரதியார்", "பாரதிதாசன்", "நாமக்கல் கவிஞர்", "கண்ணதாசன்", 1,
                        "புரட்சிக்கவிஞர் பாரதிதாசன் 'குடும்ப விளக்கு', 'பாண்டியன் பரிசு', 'அழகின் சிரிப்பு' ஆகிய நூல்களை இயற்றினார்.",
                        "'குடும்ப விளக்கு' என்ற நூலை இயற்றியவர் யார்?",
                        "பாரதியார்", "பாரதிதாசன்", "நாமக்கல் கவிஞர்", "கண்ணதாசன்", "புரட்சிக்கவிஞர் பாரதிதாசன் குடும்ப விளக்கு நூலை இயற்றினார்."),
                row("REF-ENG-01", "General English", "Part A: Grammar & Literature", "English Grammar, Vocabulary & Comprehension", "Question Tags",
                        "Choose correct question tag", "APPLICATION", "EASY",
                        "Choose the correct question tag: 'Let us go for a walk, ______?'",
                        "shan't we", "shall we", "will we", "aren't we", 1,
                        "Imperative sentences starting with 'Let us' take the question tag 'shall we?'.",
                        "சரியான Question Tag தேர்ந்தெடுக்கவும்: 'Let us go for a walk, ______?'",
                        "shan't we", "shall we", "will we", "aren't we", "'Let us' எனத் தொடங்கும் வாக்கியங்களுக்கு 'shall we' என்பது சரியான Question Tag ஆகும்."),
                row("REF-ENG-02", "General English", "Part A: Grammar & Literature", "English Grammar, Vocabulary & Comprehension", "Figures of Speech",
                        "Identify figure of speech in poetry", "CONCEPTUAL", "MEDIUM",
                        "Identify the figure of speech in the line: 'The camel is the ship of the desert.'",
                        "Simile", "Metaphor", "Personification", "Oxymoron", 1,
                        "An implied comparison between two unlike things without using 'like' or 'as' is a Metaphor.",
                        "'The camel is the ship of the desert' என்பதில் உள்ள அணி (Figure of Speech) எது?",
                        "Simile", "Metaphor", "Personification", "Oxymoron", "'like' அல்லது 'as' இன்றி நேரடியாக ஒப்பிடுவது உருவக அணி (Metaphor) ஆகும்.")
        );

        for (String[] r : bank) {
            saveQuestionPair(r);
        }
    }

    private void saveQuestionPair(String[] r) {
        String qid = r[0];
        int correctIdx = Integer.parseInt(r[13]);

        if (questionRepository.findByQuestionIdAndLanguage(qid, "EN").isEmpty()) {
            TnpscQuestion en = new TnpscQuestion();
            en.setQuestionId(qid);
            en.setExamGroup("GROUP_4");
            en.setSubject(r[1]);
            en.setUnit(r[2]);
            en.setTopic(r[3]);
            en.setSubtopic(r[4]);
            en.setLearningObjective(r[5]);
            en.setQuestionType(r[6]);
            en.setDifficulty(r[7]);
            en.setLanguage("EN");
            en.setQuestionText(r[8]);
            en.setOptions(List.of(r[9], r[10], r[11], r[12]));
            en.setCorrectAnswerIndex(correctIdx);
            en.setExplanation(r[14]);
            en.setHint("Focus on the core syllabus concept: " + r[5]);
            en.setOptionExplanations(buildOptExp(r[14], correctIdx));
            en.setQuestionOrigin("VERIFIED_REFERENCE_QUESTION");
            en.setSource("VERIFIED_REFERENCE_QUESTION");
            en.setVerificationStatus("SOURCE_VERIFIED");
            en.setSourceReference("TNPSC Group IV Official Syllabus Reference Bank");
            en.setContentFingerprint(selectionService.computeFingerprint(r[8]));
            en.setSemanticSignature(selectionService.computeSemanticSignature(r[8]));
            en.setCreatedAt(Instant.now());
            questionRepository.save(en);
        }

        if (questionRepository.findByQuestionIdAndLanguage(qid, "TA").isEmpty()) {
            TnpscQuestion ta = new TnpscQuestion();
            ta.setQuestionId(qid);
            ta.setExamGroup("GROUP_4");
            ta.setSubject(r[1]);
            ta.setUnit(r[2]);
            ta.setTopic(r[3]);
            ta.setSubtopic(r[4]);
            ta.setLearningObjective(r[5]);
            ta.setQuestionType(r[6]);
            ta.setDifficulty(r[7]);
            ta.setLanguage("TA");
            ta.setQuestionText(r[15]);
            ta.setOptions(List.of(r[16], r[17], r[18], r[19]));
            ta.setCorrectAnswerIndex(correctIdx);
            ta.setExplanation(r[20]);
            ta.setHint("பாடப்பிரிவு நோக்கம்: " + r[5]);
            ta.setOptionExplanations(buildOptExp(r[20], correctIdx));
            ta.setQuestionOrigin("VERIFIED_REFERENCE_QUESTION");
            ta.setSource("VERIFIED_REFERENCE_QUESTION");
            ta.setVerificationStatus("SOURCE_VERIFIED");
            ta.setSourceReference("TNPSC Group IV Official Syllabus Reference Bank");
            ta.setContentFingerprint(selectionService.computeFingerprint(r[15]));
            ta.setSemanticSignature(selectionService.computeSemanticSignature(r[15]));
            ta.setCreatedAt(Instant.now());
            questionRepository.save(ta);
        }
    }

    private String[] row(String qid, String subj, String unit, String topic, String subtopic,
                         String objective, String qType, String diff,
                         String enText, String e0, String e1, String e2, String e3, int idx, String enExp,
                         String taText, String t0, String t1, String t2, String t3, String taExp) {
        return new String[]{qid, subj, unit, topic, subtopic, objective, qType, diff,
                enText, e0, e1, e2, e3, String.valueOf(idx), enExp, taText, t0, t1, t2, t3, taExp};
    }

    private List<String> buildOptExp(String explanation, int correctIdx) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            list.add(i == correctIdx ? "Correct: " + explanation : "Incorrect option for this syllabus objective.");
        }
        return list;
    }

    private void seedPapers() {
        List<Integer> group4Years = List.of(2025, 2024, 2022, 2019, 2018, 2016, 2014, 2013, 2012);
        // Official PYQ paper entries start with 0 fake questions; only ADMIN-imported OFFICIAL_PREVIOUS_YEAR questions populate them!
        for (Integer yr : group4Years) {
            String code = "PYQ_GROUP_4_" + yr;
            paperRepository.findByPaperCode(code).ifPresentOrElse(existing -> {
                if (existing.getQuestionIds().stream().anyMatch(id -> id.startsWith("TNPSC-G4-Q"))) {
                    existing.setQuestionIds(new ArrayList<>());
                    existing.setQuestionCount(0);
                    paperRepository.save(existing);
                }
            }, () -> {
                TnpscExamPaper p = new TnpscExamPaper();
                p.setPaperCode(code);
                p.setTitle("TNPSC Group 4 — " + yr + " Official Previous Year Paper");
                p.setTitleTamil("TNPSC குரூப் 4 — " + yr + " முந்தைய ஆண்டு வினாத்தாள்");
                p.setExamGroup("GROUP_4");
                p.setYear(yr);
                p.setQuestionCount(0);
                p.setDurationMinutes(180);
                p.setLanguagesAvailable(List.of("TA", "EN"));
                p.setQuestionIds(new ArrayList<>());
                p.setPreviousYear(true);
                paperRepository.save(p);
            });
        }
    }
}
