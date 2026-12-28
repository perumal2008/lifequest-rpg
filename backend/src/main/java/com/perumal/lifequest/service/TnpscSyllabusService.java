package com.perumal.lifequest.service;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class TnpscSyllabusService {

    public record SyllabusTopic(
            String subject,
            String unit,
            String topic,
            List<String> subtopics,
            List<String> learningObjectives
    ) {}

    private static final List<SyllabusTopic> GROUP_4_TOPICS = List.of(
            // General Studies
            new SyllabusTopic("General Studies", "Unit I: General Science", "Physics & Scientific Instruments",
                    List.of("Force, Motion & Energy", "Electricity & Magnetism", "SI Units & Instruments", "Light & Sound"),
                    List.of(
                            "Identify SI base and derived units used in everyday physics",
                            "Explain Newton's laws of motion and everyday mechanical applications",
                            "Differentiate conductors, insulators, Ohm's law, and electric power",
                            "Explain reflection, refraction, dispersion, and optical instruments",
                            "Identify properties of sound waves, echo, and ultrasonic uses",
                            "Explain heat transfer modes: conduction, convection, and radiation",
                            "Match scientific instruments with their physical measurement quantities",
                            "Apply gravitational acceleration and pressure principles to fluids",
                            "Understand nuclear fission, fusion, and renewable energy basics",
                            "Identify properties of magnets and electromagnetic induction"
                    )),
            new SyllabusTopic("General Studies", "Unit I: General Science", "Chemistry, Acids, Bases & Biology",
                    List.of("Acids, Bases & Salts", "Elements & Compounds", "Human Physiology", "Nutrition & Diseases"),
                    List.of(
                            "Classify common acids, bases, pH scale values, and neutralization salts",
                            "Identify metallurgy, alloys, and corrosion prevention methods",
                            "Explain human digestive, respiratory, and circulatory organ functions",
                            "Match vitamins and minerals with deficiency diseases",
                            "Differentiate communicable and non-communicable diseases and vaccines",
                            "Explain photosynthesis, respiration, and plant hormone roles",
                            "Identify cell organelles and their biological functions",
                            "Explain blood groups, hemoglobin, and endocrine gland hormones",
                            "Understand fertilizers, polymers, and environmental chemistry",
                            "Identify Mendelian genetics and chromosome fundamentals"
                    )),
            new SyllabusTopic("General Studies", "Unit III: Geography of India", "Geography & Tamil Nadu Resources",
                    List.of("Physical Features", "Monsoon & Rivers", "Soil, Forests & Agriculture", "Transport & Natural Disasters"),
                    List.of(
                            "Identify major mountain ranges, passes, and physiographic divisions of India",
                            "Compare Himalayan and Peninsular rivers including Tamil Nadu river basins",
                            "Explain southwest and northeast monsoon rainfall distribution in Tamil Nadu",
                            "Classify Indian soil types and suitable crops",
                            "Identify national parks, wildlife sanctuaries, and biosphere reserves in Tamil Nadu",
                            "Locate major mineral belts, dams, and multipurpose river valley projects",
                            "Explain atmospheric layers, cyclones, and disaster management protocols",
                            "Identify major ports, railway zones, and golden quadrilateral corridors",
                            "Analyze population density, literacy, and urbanization indicators",
                            "Explain climate change, ozone depletion, and conservation treaties"
                    )),
            new SyllabusTopic("General Studies", "Unit IV: History & Culture of India", "Indus Valley Civilization",
                    List.of("Discovery & Excavation", "Major Sites", "Town Planning", "Trade, Religion & Decline"),
                    List.of(
                            "Identify the discovery, timeline, and key archaeologists of the Indus Valley Civilization",
                            "Match major Harappan sites (Mohenjo-daro, Harappa, Lothal, Kalibangan, Dholavira) with locations",
                            "Explain grid-pattern town planning, citadel, and lower town architecture",
                            "Describe covered street drainage systems and sanitation engineering",
                            "Analyze Great Bath, Granary, and Lothal dockyard archaeological structures",
                            "Explain Harappan agriculture, crops, and domestication of animals",
                            "Identify domestic and Mesopotamian trade routes, weights, and seals",
                            "Describe Harappan religious practices, Mother Goddess, and Pashupati seal",
                            "Identify bronze dancing girl, terracotta figurines, and bead-making crafts",
                            "Compare archaeological interpretations of the decline of the Indus Civilization"
                    )),
            new SyllabusTopic("General Studies", "Unit IV: History & Culture of India", "Ancient & Medieval Indian History",
                    List.of("Mauryan Empire", "Gupta Age", "Delhi Sultanate & Mughals", "Vijayanagara & Marathas"),
                    List.of(
                            "Identify the founders, capitals, and administrative structure of the Mauryan Empire",
                            "Explain Ashoka's Dhamma policy and significance of major rock edicts",
                            "Describe Gupta age contributions to science, literature, and architecture",
                            "Compare administrative reforms of the Delhi Sultanate rulers",
                            "Explain Mughal mansabdari system, Akbar's policies, and architecture",
                            "Identify Vijayanagara Empire rulers, Krishnadevaraya, and Nayak system",
                            "Explain Bhakti and Sufi movements and their social impact",
                            "Identify Maratha Ashtapradhan council and Chhatrapati Shivaji's administration",
                            "Trace Indo-Islamic and Dravidian temple architectural styles",
                            "Sequence major ancient and medieval battles and dynasties chronologically"
                    )),
            new SyllabusTopic("General Studies", "Unit V: Indian Polity", "Indian Constitution & Governance",
                    List.of("Preamble & Fundamental Rights", "DPSP & Duties", "Parliament & Executive", "Panchayati Raj & Judiciary"),
                    List.of(
                            "Explain Preamble ideals, Constituent Assembly formation, and borrowed features",
                            "Identify Fundamental Rights (Articles 12–35) and constitutional writs",
                            "Distinguish Directive Principles of State Policy and Fundamental Duties",
                            "Explain powers of President, Prime Minister, Governor, and Chief Minister",
                            "Compare Lok Sabha, Rajya Sabha, and State Legislative procedures",
                            "Explain Supreme Court and High Court jurisdiction and judicial review",
                            "Describe 73rd and 74th Amendments and three-tier Panchayati Raj governance",
                            "Identify Constitutional Bodies: Election Commission, UPSC, CAG, Finance Commission",
                            "Explain Emergency provisions (Articles 352, 356, 360) and amendment procedure (Art. 368)",
                            "Identify Right to Information Act, Lokpal, and consumer protection mechanisms"
                    )),
            new SyllabusTopic("General Studies", "Unit VI: Indian Economy", "Indian Economy & Five-Year Plans",
                    List.of("National Income & Planning", "RBI & Fiscal Policy", "GST & Public Finance", "Agriculture & Poverty Alleviation"),
                    List.of(
                            "Differentiate GDP, GNP, NNP, and per capita income concepts",
                            "Trace objectives and achievements of Five-Year Plans and NITI Aayog",
                            "Explain RBI monetary policy tools: Repo, Reverse Repo, CRR, and SLR",
                            "Understand Goods and Services Tax (GST) structure and Finance Commission role",
                            "Explain Green Revolution, food security, and PDS mechanisms",
                            "Identify major poverty alleviation and rural employment schemes",
                            "Distinguish direct and indirect taxes and fiscal deficit indicators",
                            "Analyze industrial policy reforms and Make in India / MSME initiatives",
                            "Explain demographic dividend and human development index indicators",
                            "Evaluate Tamil Nadu's industrial, welfare, and social sector performance"
                    )),
            new SyllabusTopic("General Studies", "Unit VII: Indian National Movement", "Freedom Struggle & Tamil Nadu Leaders",
                    List.of("1857 Revolt & INC", "Gandhian Era", "Revolutionary Movements", "TN Freedom Fighters"),
                    List.of(
                            "Identify causes, leaders, and consequences of the 1857 Revolt and Vellore Mutiny (1806)",
                            "Explain founding of Indian National Congress and Moderate vs Extremist phases",
                            "Sequence Non-Cooperation, Civil Disobedience (Dandi & Vedaranyam), and Quit India",
                            "Identify contributions of Subhas Chandra Bose, Bhagat Singh, and INA",
                            "Highlight Tamil Nadu freedom fighters: V.O.C., Bharathiyar, Kamaraj, Rajaji, Tiruppur Kumaran",
                            "Explain Swadeshi Steam Navigation Company and Tamil Nadu anti-colonial protests",
                            "Identify Government of India Acts (1909, 1919, 1935) and Independence Act 1947",
                            "Trace socio-religious reform movements: Brahmo Samaj, Arya Samaj, Vaikunda Swamigal",
                            "Explain women's participation in the freedom movement in Tamil Nadu",
                            "Sequence key Congress sessions, pacts (Lucknow, Gandhi-Irwin, Poona), and commissions"
                    )),
            new SyllabusTopic("General Studies", "Unit VIII & IX: Tamil Nadu Heritage & Development", "History, Culture & Administration of Tamil Nadu",
                    List.of("Sangam Literature & Society", "Thirukkural", "Justice Party & Self-Respect", "TN Welfare & E-Governance"),
                    List.of(
                            "Explain Sangam age Ettuthogai, Pathupattu, and five-fold landscape (Aintinai)",
                            "Apply ethical, political, and administrative principles of Thirukkural",
                            "Trace Justice Party, Non-Brahmin Manifesto, and Periyar's Self-Respect Movement",
                            "Identify C.N. Annadurai, K. Kamaraj, and social justice reservation milestones in TN",
                            "Explain Keezhadi, Adichanallur, and Porunai archaeological findings",
                            "Identify Chera, Chola, Pandya, and Pallava administration and temple heritage",
                            "Analyze Tamil Nadu's Noon Meal Scheme, Samathuvapuram, and women welfare schemes",
                            "Evaluate Tamil Nadu's e-governance, literacy, and healthcare indicators",
                            "Identify classical Tamil epics Silappathikaram and Manimekalai",
                            "Explain role of Tamil scholars: U.V. Swaminatha Iyer, Maraimalai Adigal, Parithimar Kalaignar"
                    )),

            // Aptitude and Mental Ability
            new SyllabusTopic("Aptitude and Mental Ability", "Quantitative Aptitude", "Simplification & Percentage",
                    List.of("BODMAS & Surds", "Percentage Increase/Decrease", "Successive Percentage", "Ratio Conversion"),
                    List.of(
                            "Evaluate multi-operation arithmetic expressions using BODMAS rules",
                            "Calculate percentage of a quantity and reverse-percentage original values",
                            "Solve successive percentage change and population/price variation problems",
                            "Convert fractions, decimals, and ratios into percentages accurately",
                            "Solve percentage-based examination mark and pass/fail problems",
                            "Compute algebraic identities such as (a+b)^2 and a^2 - b^2 in simplification",
                            "Solve income, expenditure, and savings percentage word problems",
                            "Compare fractional magnitudes quickly without full decimal expansion"
                    )),
            new SyllabusTopic("Aptitude and Mental Ability", "Quantitative Aptitude", "HCF, LCM & Ratio and Proportion",
                    List.of("Prime Factorization", "Word Problems on Bells/Tiles", "Direct & Inverse Proportion", "Partnership & Mixtures"),
                    List.of(
                            "Compute HCF and LCM of integers and algebraic expressions",
                            "Apply the identity HCF * LCM = Product of two numbers",
                            "Solve remainder and synchronized interval (bells/traffic lights) word problems",
                            "Compute compound ratios and missing terms in proportions",
                            "Solve partnership profit-sharing problems with varying capital and time",
                            "Solve mixture and allegation ratio problems",
                            "Distribute quantities in given multi-term ratios (A:B:C)",
                            "Solve age-based ratio problems with past and future conditions"
                    )),
            new SyllabusTopic("Aptitude and Mental Ability", "Quantitative Aptitude", "Simple & Compound Interest",
                    List.of("Simple Interest Formula", "Compound Interest", "Difference CI - SI", "Rate & Time Calculation"),
                    List.of(
                            "Calculate Simple Interest, Principal, Rate, or Time using SI = PRT/100",
                            "Compute Compound Interest compounded annually and half-yearly",
                            "Calculate the 2-year difference between Compound and Simple Interest (P*(R/100)^2)",
                            "Solve doubling/tripling money time-period problems",
                            "Find rate of interest when amount at two different years is given",
                            "Compare returns between SI and CI investments over 2–3 years"
                    )),
            new SyllabusTopic("Aptitude and Mental Ability", "Quantitative Aptitude", "Area, Volume & Time and Work",
                    List.of("2D Mensuration", "3D Cylinder, Cone & Sphere", "Time & Work Efficiency", "Pipes & Cisterns"),
                    List.of(
                            "Compute area and perimeter of triangles, rectangles, squares, and circles",
                            "Compute surface area and volume of cube, cuboid, cylinder, cone, and sphere",
                            "Solve combined work rate problems (1/A + 1/B) and remaining-work problems",
                            "Apply M1*D1*H1/W1 = M2*D2*H2/W2 chain rule to workforce problems",
                            "Solve pipes and cisterns filling and draining problems",
                            "Solve mensuration scaling problems when radius or side changes by a percentage"
                    )),
            new SyllabusTopic("Aptitude and Mental Ability", "Logical Reasoning", "Puzzles, Number Series & Coding-Decoding",
                    List.of("Number & Alpha Series", "Coding-Decoding", "Dice & Visual Reasoning", "Blood Relations & Direction"),
                    List.of(
                            "Identify arithmetic, geometric, square/cube, and alternating number series patterns",
                            "Solve letter-shift and symbol substitution coding-decoding problems",
                            "Solve blood relation family tree puzzles",
                            "Compute final direction and shortest displacement using Pythagoras theorem",
                            "Determine opposite faces of standard and unfolded dice",
                            "Solve syllogism, seating arrangement, and calendar/clock reasoning problems"
                    )),

            // Language sections
            new SyllabusTopic("General Tamil", "Part A: இலக்கணம் & இலக்கியம்", "Tamil Grammar & Literature",
                    List.of("பொருத்துதல் & பிரித்தெழுதுதல்", "எழுத்து, சொல், பொருள்", "திருக்குறள் & அறநூல்கள்", "தமிழறிஞர்கள் & தொண்டு"),
                    List.of(
                            "Identify correct word splitting (பிரித்தெழுதுதல்) and sandhi rules",
                            "Match synonyms, antonyms, and classical Tamil idioms accurately",
                            "Identify Tinai, Paal, En, Idam, and Kaalam grammatical categories",
                            "Identify authors and themes of Pathinenkilkanakku and Sangam works",
                            "Apply Thirukkural couplets and moral themes to governance",
                            "Identify contributions of Bharathiyar, Bharathidasan, and Tamil scholars"
                    )),
            new SyllabusTopic("General English", "Part A: Grammar & Literature", "English Grammar, Vocabulary & Comprehension",
                    List.of("Tenses & Voice", "Prepositions & Articles", "Synonyms, Antonyms & Idioms", "Prose & Poetry Figures"),
                    List.of(
                            "Select grammatically accurate tense, voice, and subject-verb agreement",
                            "Choose correct prepositions, articles, and question tags in context",
                            "Identify synonyms, antonyms, prefixes, suffixes, and phrasal verbs",
                            "Transform direct/indirect speech and simple/compound/complex sentences",
                            "Identify figures of speech (simile, metaphor, alliteration, personification)",
                            "Recall authors, themes, and lines from prescribed TNPSC prose and poetry"
                    ))
    );

    public Map<String, Object> getFullSyllabus() {
        Map<String, Map<String, List<SyllabusTopic>>> grouped = new LinkedHashMap<>();
        for (SyllabusTopic t : GROUP_4_TOPICS) {
            grouped.computeIfAbsent(t.subject(), k -> new LinkedHashMap<>())
                    .computeIfAbsent(t.unit(), k -> new ArrayList<>())
                    .add(t);
        }

        List<Map<String, Object>> subjects = new ArrayList<>();
        for (Map.Entry<String, Map<String, List<SyllabusTopic>>> subjEntry : grouped.entrySet()) {
            List<Map<String, Object>> units = new ArrayList<>();
            for (Map.Entry<String, List<SyllabusTopic>> unitEntry : subjEntry.getValue().entrySet()) {
                List<Map<String, Object>> topics = unitEntry.getValue().stream().map(st -> {
                    Map<String, Object> tm = new LinkedHashMap<>();
                    tm.put("topic", st.topic());
                    tm.put("subtopics", st.subtopics());
                    tm.put("learningObjectives", st.learningObjectives());
                    return tm;
                }).toList();
                units.add(Map.of("unit", unitEntry.getKey(), "topics", topics));
            }
            subjects.add(Map.of("subject", subjEntry.getKey(), "units", units));
        }

        return Map.of(
                "examGroup", "GROUP_4",
                "examPattern", Map.of(
                        "totalQuestions", 200,
                        "durationMinutes", 180,
                        "totalMarks", 300,
                        "marksPerQuestion", 1.5,
                        "sections", List.of(
                                Map.of("name", "Part A: General Tamil / General English", "questions", 100, "marks", 150),
                                Map.of("name", "Part B: General Studies (75) + Aptitude & Mental Ability (25)", "questions", 100, "marks", 150)
                        )
                ),
                "subjects", subjects
        );
    }

    public List<SyllabusTopic> getAllTopics() {
        return GROUP_4_TOPICS;
    }

    public Optional<SyllabusTopic> findTopic(String topicName) {
        if (topicName == null || topicName.isBlank()) return Optional.empty();
        String norm = topicName.trim().toLowerCase();
        return GROUP_4_TOPICS.stream()
                .filter(t -> t.topic().toLowerCase().equals(norm) || t.topic().toLowerCase().contains(norm))
                .findFirst();
    }

    public List<String> buildCoveragePlan(String subject, String topic, int count) {
        Optional<SyllabusTopic> found = findTopic(topic);
        List<String> pool = new ArrayList<>();
        if (found.isPresent()) {
            pool.addAll(found.get().learningObjectives());
        } else {
            // Pull distinct objectives across the requested subject or all topics
            GROUP_4_TOPICS.stream()
                    .filter(t -> subject == null || subject.isBlank() || t.subject().equalsIgnoreCase(subject.trim()))
                    .forEach(t -> pool.addAll(t.learningObjectives()));
            if (pool.isEmpty()) {
                GROUP_4_TOPICS.forEach(t -> pool.addAll(t.learningObjectives()));
            }
        }

        List<String> plan = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (i < pool.size()) {
                plan.add(pool.get(i));
            } else {
                String base = topic != null && !topic.isBlank() ? topic : (subject != null ? subject : "TNPSC Syllabus");
                plan.add(base + " — Applied Objective #" + (i + 1) + " (distinct scenario, chronology, or calculation)");
            }
        }
        return plan;
    }
}
