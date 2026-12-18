package com.perumal.lifequest.config;

import com.perumal.lifequest.model.AchievementCatalog;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.SkillCatalog;
import com.perumal.lifequest.repository.AchievementCatalogRepository;
import com.perumal.lifequest.repository.SkillCatalogRepository;
import org.bson.Document;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SeedDataInitializer implements CommandLineRunner {

    private final SkillCatalogRepository skillCatalogRepository;
    private final AchievementCatalogRepository achievementCatalogRepository;
    private final MongoTemplate mongoTemplate;

    public SeedDataInitializer(SkillCatalogRepository skillCatalogRepository,
                               AchievementCatalogRepository achievementCatalogRepository,
                               MongoTemplate mongoTemplate) {
        this.skillCatalogRepository = skillCatalogRepository;
        this.achievementCatalogRepository = achievementCatalogRepository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(String... args) {
        ensureXpSyncPartialIndex();
        seedSkills();
        seedAchievements();
    }

    public void ensureXpSyncPartialIndex() {
        var indexOps = mongoTemplate.indexOps("xp_transactions");
        for (var info : indexOps.getIndexInfo()) {
            if ("user_sync_unique".equals(info.getName())) {
                // Drop legacy compound sparse index that broke null clientSyncId inserts
                indexOps.dropIndex("user_sync_unique");
            }
        }
        indexOps.ensureIndex(new Index()
                .named("user_sync_partial_unique")
                .on("userId", Sort.Direction.ASC)
                .on("clientSyncId", Sort.Direction.ASC)
                .unique()
                .partial(PartialIndexFilter.of(new Document("clientSyncId", new Document("$type", "string")))));
    }

    public void seedSkills() {
        List<SkillCatalog> skills = List.of(
                // 1. Computer Science
                skill("CS_FUNDAMENTALS", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Computer Fundamentals", 1, List.of(),
                        List.of("Binary & logic gates", "CPU memory hierarchy", "I/O & instruction cycle"),
                        "Diagram and explain how a CPU executes an instruction from fetch to write-back.",
                        "Explain the role of registers, cache, and RAM in reducing execution latency.", 25, Enums.AttributeKey.ACADEMIC_INTELLIGENCE),
                skill("CS_DSA", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Data Structures", 2, List.of("CS_FUNDAMENTALS", "PROG_PROBLEM_SOLVING"),
                        List.of("Arrays & linked lists", "Stacks, queues & hash maps", "Trees, heaps & graphs"),
                        "Implement a hash map and BFS/DFS graph traversal from scratch with unit tests.",
                        "Compare time and space complexity of balanced BST vs hash table lookups.", 40, Enums.AttributeKey.PROBLEM_SOLVING),
                skill("CS_ALGORITHMS", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Algorithms", 3, List.of("CS_DSA"),
                        List.of("Divide & conquer", "Dynamic programming", "Greedy & shortest-path algorithms"),
                        "Solve 3 medium algorithmic problems using DP or Dijkstra and document complexity proofs.",
                        "Explain overlapping subproblems vs greedy-choice property with concrete examples.", 50, Enums.AttributeKey.PROBLEM_SOLVING),
                skill("CS_OS", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Operating Systems", 2, List.of("CS_FUNDAMENTALS"),
                        List.of("Processes & threads", "CPU scheduling & deadlocks", "Virtual memory & paging"),
                        "Simulate a producer-consumer queue with thread synchronization and deadlock avoidance.",
                        "Explain the four Coffman conditions required for deadlock and how to break one.", 40, Enums.AttributeKey.ACADEMIC_INTELLIGENCE),
                skill("CS_NETWORKS", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Computer Networks", 2, List.of("CS_FUNDAMENTALS"),
                        List.of("OSI & TCP/IP layers", "DNS, HTTP/HTTPS & TLS handshake", "Routing & subnetting"),
                        "Capture or trace an HTTP/TLS request lifecycle across DNS, TCP handshake, and response.",
                        "Explain why TCP uses a 3-way handshake and how TLS secures application payload.", 40, Enums.AttributeKey.CYBERSECURITY),
                skill("CS_DBMS", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Database Systems", 2, List.of("CS_DSA"),
                        List.of("Relational & document modeling", "Indexing & query plans", "ACID & transactions"),
                        "Design normalized vs document schemas and verify index usage via explain output.",
                        "When should a unique compound index be used, and what write overhead does it introduce?", 40, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("CS_COMPILER", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Compiler Design", 4, List.of("CS_ALGORITHMS", "CS_OS"),
                        List.of("Lexical analysis & tokenization", "Recursive descent parsing & AST", "Code generation"),
                        "Build a small expression tokenizer, AST parser, and evaluator for arithmetic + variables.",
                        "Describe the difference between lexical scanning, syntax parsing, and semantic checking.", 55, Enums.AttributeKey.ACADEMIC_INTELLIGENCE),
                skill("CS_SWE", Enums.SkillTreeCategory.COMPUTER_SCIENCE, "Software Engineering", 3, List.of("CS_DSA", "PROG_OOP"),
                        List.of("Modular architecture & SOLID", "Automated testing & CI", "Version control workflows"),
                        "Refactor a multi-module feature with clean service boundaries and passing automated tests.",
                        "Explain separation of concerns and why deterministic backend validation protects integrity.", 45, Enums.AttributeKey.CAREER_READINESS),

                // 2. Programming
                skill("PROG_C", Enums.SkillTreeCategory.PROGRAMMING, "C Programming", 1, List.of(),
                        List.of("Pointers & memory layout", "Structs & dynamic allocation", "File I/O"),
                        "Write a memory-safe linked list or CLI utility in C without leaks.",
                        "Explain stack vs heap allocation and why dangling pointers occur.", 30, Enums.AttributeKey.PROGRAMMING_SKILLS),
                skill("PROG_CPP", Enums.SkillTreeCategory.PROGRAMMING, "C++", 2, List.of("PROG_C"),
                        List.of("RAII & smart pointers", "STL containers & algorithms", "Templates"),
                        "Solve 5 STL-based algorithmic problems using modern C++17 idioms.",
                        "How does RAII prevent resource leaks during exceptions?", 35, Enums.AttributeKey.PROGRAMMING_SKILLS),
                skill("PROG_JAVA", Enums.SkillTreeCategory.PROGRAMMING, "Java", 2, List.of("PROG_OOP"),
                        List.of("JVM & collections", "Streams & exceptions", "Spring ecosystem readiness"),
                        "Build a tested Java service handling validation, records, and collections.",
                        "Compare List, Set, and Map performance characteristics in Java.", 35, Enums.AttributeKey.PROGRAMMING_SKILLS),
                skill("PROG_PYTHON", Enums.SkillTreeCategory.PROGRAMMING, "Python", 1, List.of(),
                        List.of("Data structures & comprehensions", "Virtual environments & packaging", "Clean scripting"),
                        "Build a clean CLI data parser or automation script with pytest checks.",
                        "Explain mutable vs immutable types in Python and common default-argument pitfalls.", 30, Enums.AttributeKey.PROGRAMMING_SKILLS),
                skill("PROG_JS", Enums.SkillTreeCategory.PROGRAMMING, "JavaScript", 1, List.of(),
                        List.of("ES6+ syntax & closures", "Promises & async/await", "DOM & fetch lifecycle"),
                        "Implement an async API client module with retry/error normalization.",
                        "Explain the JavaScript event loop, microtasks, and async/await error propagation.", 30, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("PROG_OOP", Enums.SkillTreeCategory.PROGRAMMING, "Object-Oriented Programming", 2, List.of("PROG_C"),
                        List.of("Encapsulation & abstraction", "Interfaces & composition", "Polymorphism"),
                        "Model a domain hierarchy favoring composition over inheritance.",
                        "Why does favoring interfaces and composition reduce coupling compared to deep inheritance?", 35, Enums.AttributeKey.PROGRAMMING_SKILLS),
                skill("PROG_PROBLEM_SOLVING", Enums.SkillTreeCategory.PROGRAMMING, "Problem-Solving", 2, List.of("PROG_PYTHON"),
                        List.of("Edge-case analysis", "Time/space trade-offs", "Systematic debugging"),
                        "Solve 5 coding challenges across arrays, strings, and recursion with test cases.",
                        "Describe your step-by-step debugging method when a test fails silently.", 40, Enums.AttributeKey.PROBLEM_SOLVING),

                // 3. Full-Stack Development
                skill("FS_HTML", Enums.SkillTreeCategory.FULL_STACK, "HTML5", 1, List.of(),
                        List.of("Semantic landmarks", "Accessible forms & ARIA", "Media & metadata"),
                        "Build a semantic, keyboard-accessible multi-section page passing validation.",
                        "Why do semantic elements improve both accessibility and maintainability?", 20, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_CSS", Enums.SkillTreeCategory.FULL_STACK, "CSS3", 1, List.of("FS_HTML"),
                        List.of("Flexbox & CSS Grid", "Custom properties & theming", "Responsive breakpoints"),
                        "Create a responsive dark-theme layout with custom CSS variables and zero frameworks.",
                        "Compare Flexbox and CSS Grid use cases in responsive dashboards.", 25, Enums.AttributeKey.CREATIVITY),
                skill("FS_REACT", Enums.SkillTreeCategory.FULL_STACK, "React", 2, List.of("FS_CSS", "PROG_JS"),
                        List.of("Hooks & state lifting", "Routing & protected layouts", "Form handling & testing"),
                        "Build a reusable CRUD view with React Router, loading/error states, and tests.",
                        "Explain dependency arrays in useEffect and how stale closures occur.", 40, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_NODE", Enums.SkillTreeCategory.FULL_STACK, "Node.js", 2, List.of("PROG_JS"),
                        List.of("Event-driven runtime", "HTTP/Middleware pipelines", "Tooling & scripts"),
                        "Build a small Node script or proxy handling JSON validation and streams.",
                        "Explain non-blocking I/O in Node.js and when CPU-bound work blocks the loop.", 35, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_SPRING", Enums.SkillTreeCategory.FULL_STACK, "Spring Boot", 3, List.of("PROG_JAVA", "CS_SWE"),
                        List.of("Dependency injection & REST", "Spring Security & validation", "Exception advice"),
                        "Build a validated Spring Boot endpoint with service layer and MockMvc test.",
                        "How does Spring Security filter chain process JWT authentication before controllers?", 45, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_REST", Enums.SkillTreeCategory.FULL_STACK, "REST APIs", 3, List.of("FS_SPRING"),
                        List.of("Resource modeling & status codes", "Pagination & idempotency", "Error contracts"),
                        "Design and verify CRUD + idempotent action endpoints with HTTP status tests.",
                        "Explain idempotency and why client-supplied XP totals must never be trusted.", 40, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_MONGODB", Enums.SkillTreeCategory.FULL_STACK, "MongoDB", 3, List.of("CS_DBMS", "FS_SPRING"),
                        List.of("Document schema design", "Compound unique indexes", "Aggregation & Atlas"),
                        "Configure indexed collections and verify duplicate prevention in MongoDB.",
                        "When should data be embedded vs referenced across separate collections?", 40, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_AUTH", Enums.SkillTreeCategory.FULL_STACK, "Authentication", 3, List.of("FS_REST"),
                        List.of("BCrypt hashing", "Access & refresh JWT rotation", "User data isolation"),
                        "Implement login, refresh rotation, and 403 ownership isolation tests.",
                        "Why use short-lived access JWTs with rotatable hashed refresh tokens?", 45, Enums.AttributeKey.CYBERSECURITY),
                skill("FS_DOCKER", Enums.SkillTreeCategory.FULL_STACK, "Docker", 3, List.of("CS_OS", "FS_REST"),
                        List.of("Multi-stage Dockerfiles", "Container env injection", "Image minimization"),
                        "Package a Spring Boot API with a multi-stage Dockerfile and non-root runtime.",
                        "Why do multi-stage builds shrink production images and reduce attack surface?", 40, Enums.AttributeKey.FULL_STACK_DEVELOPMENT),
                skill("FS_DEPLOY", Enums.SkillTreeCategory.FULL_STACK, "Deployment", 4, List.of("FS_DOCKER", "FS_AUTH", "FS_REACT"),
                        List.of("CORS & TLS configuration", "Env secret hygiene", "Health checks & rollback"),
                        "Deploy frontend and backend with separate prod env vars and verify CORS + health check.",
                        "Explain how CORS, HTTPS, and secret separation protect deployed full-stack apps.", 50, Enums.AttributeKey.CAREER_READINESS),

                // 4. Cybersecurity
                skill("CYBER_NETWORKING", Enums.SkillTreeCategory.CYBERSECURITY, "Security Networking", 2, List.of("CS_NETWORKS"),
                        List.of("Packet flow & firewalls", "Ports, NAT & VPNs", "Traffic inspection"),
                        "Analyze safe local packet captures or firewall rules in a controlled lab.",
                        "How does least-privilege firewall egress/ingress filtering limit lateral movement?", 35, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_LINUX", Enums.SkillTreeCategory.CYBERSECURITY, "Linux Administration", 2, List.of("CS_OS"),
                        List.of("Permissions & users", "Systemd & logs", "Process & socket auditing"),
                        "Audit file permissions, service units, and auth logs on a local Linux sandbox.",
                        "Explain Unix permissions (chmod/umask) and why services shouldn't run as root.", 35, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_CRYPTO", Enums.SkillTreeCategory.CYBERSECURITY, "Cryptography", 3, List.of("CYBER_NETWORKING"),
                        List.of("Symmetric vs asymmetric encryption", "Password hashing (BCrypt/Argon2)", "HMAC & signatures"),
                        "Verify SHA-256 token hashing vs BCrypt salted password storage in code.",
                        "Why is plain SHA-256 unsafe for passwords whereas BCrypt/Argon2 are appropriate?", 45, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_WEB", Enums.SkillTreeCategory.CYBERSECURITY, "Web Security", 3, List.of("FS_AUTH", "CYBER_NETWORKING"),
                        List.of("OWASP Top 10", "XSS, CSRF & CORS", "Broken Object Level Auth (BOLA)"),
                        "Audit an API for BOLA/IDOR and write negative authorization tests.",
                        "Explain Broken Object Level Authorization and how backend ownership checks block it.", 45, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_ETHICAL", Enums.SkillTreeCategory.CYBERSECURITY, "Ethical Hacking Labs", 3, List.of("CYBER_LINUX", "CYBER_WEB"),
                        List.of("Authorized scope rules", "Local CTF enumeration", "Responsible reporting"),
                        "Complete an authorized local vulnerable lab/CTF and write a remediation report.",
                        "Why is explicit written authorization mandatory before any security testing?", 45, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_VULN", Enums.SkillTreeCategory.CYBERSECURITY, "Vulnerability Assessment", 4, List.of("CYBER_ETHICAL"),
                        List.of("Dependency & CVE scanning", "Severity triage (CVSS)", "Patch verification"),
                        "Run a dependency audit on a codebase and prioritize remediation steps.",
                        "How do CVSS base score, exploitability, and asset exposure guide patching?", 50, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_SECURE_CODE", Enums.SkillTreeCategory.CYBERSECURITY, "Secure Coding", 3, List.of("CYBER_WEB", "CS_SWE"),
                        List.of("Input validation & allowlists", "Safe error handling", "Secret management"),
                        "Harden REST controllers against injection, mass assignment, and secret leaks.",
                        "Explain why allowlist validation outperforms blocklists for user input.", 45, Enums.AttributeKey.CYBERSECURITY),
                skill("CYBER_FORENSICS", Enums.SkillTreeCategory.CYBERSECURITY, "Digital Forensics", 4, List.of("CYBER_LINUX", "CYBER_CRYPTO"),
                        List.of("Log timeline reconstruction", "Hash integrity & chain of custody", "Artifact triage"),
                        "Reconstruct an incident timeline from sample audit logs while verifying file hashes.",
                        "Why must evidence hashes be captured before analyzing system artifacts?", 50, Enums.AttributeKey.CRITICAL_THINKING),
                skill("CYBER_GRC", Enums.SkillTreeCategory.CYBERSECURITY, "Governance, Risk & Compliance", 4, List.of("CYBER_VULN"),
                        List.of("Risk matrices", "Data privacy & retention", "Security policies & audits"),
                        "Draft a data export, audit logging, and access control compliance checklist.",
                        "How do audit logs and least-privilege controls support incident accountability?", 45, Enums.AttributeKey.CYBERSECURITY),

                // 5. AI/ML and LLMs
                skill("AI_PYTHON", Enums.SkillTreeCategory.AI_ML_LLMS, "Python for AI", 1, List.of("PROG_PYTHON"),
                        List.of("NumPy vectorized ops", "Pandas dataframes", "Reproducible notebooks/scripts"),
                        "Clean and summarize a tabular dataset cleanly in Python without leakage.",
                        "Why does vectorized NumPy outperform Python loops on numeric arrays?", 30, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_MATH", Enums.SkillTreeCategory.AI_ML_LLMS, "Mathematics for AI", 2, List.of("AI_PYTHON"),
                        List.of("Linear algebra & dot products", "Gradients & chain rule", "Optimization intuition"),
                        "Implement gradient descent from scratch on a linear regression loss.",
                        "Explain what the gradient vector represents during model optimization.", 40, Enums.AttributeKey.ACADEMIC_INTELLIGENCE),
                skill("AI_STATS", Enums.SkillTreeCategory.AI_ML_LLMS, "Statistics", 2, List.of("AI_PYTHON"),
                        List.of("Distributions & variance", "Hypothesis testing", "Precision/recall & ROC"),
                        "Evaluate a classifier with confusion matrix, precision, recall, and F1.",
                        "When can high accuracy mislead on an imbalanced dataset?", 40, Enums.AttributeKey.CRITICAL_THINKING),
                skill("AI_DATA_ANALYSIS", Enums.SkillTreeCategory.AI_ML_LLMS, "Data Analysis", 2, List.of("AI_STATS"),
                        List.of("Exploratory data analysis", "Missing values & outliers", "Feature engineering"),
                        "Produce a clean EDA report identifying anomalies and leakage risks.",
                        "Why must scaling/imputation fit only on training data before validation?", 35, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_ML", Enums.SkillTreeCategory.AI_ML_LLMS, "Machine Learning", 3, List.of("AI_MATH", "AI_DATA_ANALYSIS"),
                        List.of("Train/val/test split", "Linear/tree ensembles", "Regularization & cross-validation"),
                        "Train and benchmark two ML models with k-fold cross-validation.",
                        "Explain bias-variance tradeoff and how regularization controls overfitting.", 45, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_DL", Enums.SkillTreeCategory.AI_ML_LLMS, "Deep Learning", 3, List.of("AI_ML"),
                        List.of("MLP & backpropagation", "Activations & normalization", "Transformers intuition"),
                        "Train a small neural network and log training vs validation loss curves.",
                        "Why do residual connections and normalization stabilize deep network training?", 50, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_NLP", Enums.SkillTreeCategory.AI_ML_LLMS, "Natural Language Processing", 3, List.of("AI_ML"),
                        List.of("Tokenization & subwords", "Sequence classification", "Evaluation metrics"),
                        "Build a text classification or entity extraction baseline with error analysis.",
                        "How does subword tokenization solve out-of-vocabulary word issues?", 45, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_LLM_FUND", Enums.SkillTreeCategory.AI_ML_LLMS, "LLM Fundamentals", 3, List.of("AI_DL", "AI_NLP"),
                        List.of("Attention & context windows", "Decoding parameters", "Hallucination risks"),
                        "Design a schema-validated LLM call with deterministic fallback handling.",
                        "Why can LLMs fabricate facts and how does grounding mitigate it?", 45, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_PROMPTING", Enums.SkillTreeCategory.AI_ML_LLMS, "Prompt Engineering", 2, List.of("AI_PYTHON"),
                        List.of("Role & constraint framing", "Structured JSON outputs", "Prompt injection awareness"),
                        "Write a prompt template enforcing strict JSON schema and grounding rules.",
                        "How do you prevent user chat inputs from overriding system instructions?", 35, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_EMBEDDINGS", Enums.SkillTreeCategory.AI_ML_LLMS, "Embeddings", 3, List.of("AI_LLM_FUND"),
                        List.of("Dense vector representations", "Cosine similarity", "Chunking strategies"),
                        "Compute cosine similarity across document chunks and verify top-k matches.",
                        "Why does chunk overlap matter when embedding technical documentation?", 40, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_VECTOR_DB", Enums.SkillTreeCategory.AI_ML_LLMS, "Vector Databases", 4, List.of("AI_EMBEDDINGS", "CS_DBMS"),
                        List.of("ANN indexing (HNSW/IVF)", "Metadata filtering", "Hybrid search"),
                        "Index sample knowledge chunks with metadata filters and evaluate recall.",
                        "Compare exact cosine search vs approximate nearest neighbor indexing.", 45, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_RAG", Enums.SkillTreeCategory.AI_ML_LLMS, "RAG Systems", 4, List.of("AI_VECTOR_DB", "AI_PROMPTING"),
                        List.of("Retriever-reader pipeline", "Citation grounding", "Faithfulness evaluation"),
                        "Build a small grounded RAG pipeline with source citations and refusal on missing context.",
                        "What are the main failure modes in RAG retrieval vs generation?", 55, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),
                skill("AI_APP_DEV", Enums.SkillTreeCategory.AI_ML_LLMS, "AI Application Development", 4, List.of("AI_RAG", "FS_REST"),
                        List.of("Provider abstraction", "Rate limits & fallbacks", "Safety & audit logging"),
                        "Integrate an AI provider abstraction with rule-based fallback and output validation.",
                        "Why should AI never silently mutate core database records without backend checks?", 55, Enums.AttributeKey.AI_AND_MACHINE_LEARNING),

                // 6. Communication
                skill("COMM_ENGLISH", Enums.SkillTreeCategory.COMMUNICATION, "English Communication", 1, List.of(),
                        List.of("Clarity & conciseness", "Active listening", "Structured explanation"),
                        "Summarize a technical concept clearly in 150 words without jargon overload.",
                        "Write a concise 3-sentence summary of a complex project you built or studied.", 25, Enums.AttributeKey.COMMUNICATION),
                skill("COMM_WRITING", Enums.SkillTreeCategory.COMMUNICATION, "Technical Writing", 2, List.of("COMM_ENGLISH"),
                        List.of("Architecture docs & READMEs", "Bug reports", "Actionable specs"),
                        "Author a clean README with prerequisites, setup steps, and failure notes.",
                        "What distinguishes clear engineering documentation from vague prose?", 30, Enums.AttributeKey.COMMUNICATION),
                skill("COMM_PRESENTATION", Enums.SkillTreeCategory.COMMUNICATION, "Presentation", 2, List.of("COMM_WRITING"),
                        List.of("Slide storytelling", "Visual hierarchy", "Live demo prep"),
                        "Prepare and deliver a 5-minute structured technical walkthrough.",
                        "How should a technical demo open so both technical and non-technical listeners follow?", 35, Enums.AttributeKey.COMMUNICATION),
                skill("COMM_SPEAKING", Enums.SkillTreeCategory.COMMUNICATION, "Public Speaking", 3, List.of("COMM_PRESENTATION"),
                        List.of("Pacing & vocal projection", "Handling Q&A", "Confidence under pressure"),
                        "Record or deliver a live talk and log structured feedback.",
                        "How do you handle an audience question when you do not know the exact answer?", 40, Enums.AttributeKey.COMMUNICATION),
                skill("COMM_INTERVIEW", Enums.SkillTreeCategory.COMMUNICATION, "Interview Skills", 3, List.of("COMM_ENGLISH", "CS_DSA"),
                        List.of("STAR behavioral stories", "Thinking aloud in coding", "Trade-off articulation"),
                        "Complete a mock technical + HR interview and critique two answers.",
                        "Provide a concise STAR-structured summary of solving a real technical obstacle.", 45, Enums.AttributeKey.CAREER_READINESS),
                skill("COMM_TEAMWORK", Enums.SkillTreeCategory.COMMUNICATION, "Teamwork", 2, List.of("COMM_ENGLISH"),
                        List.of("Code review etiquette", "Constructive feedback", "Async coordination"),
                        "Write constructive, actionable review feedback on a piece of code or design.",
                        "How do you disagree respectfully on an architectural trade-off in a team?", 30, Enums.AttributeKey.EMOTIONAL_INTELLIGENCE),

                // 7. Finance
                skill("FIN_BUDGETING", Enums.SkillTreeCategory.FINANCE, "Budgeting", 1, List.of(),
                        List.of("Income vs fixed/variable spend", "Needs vs wants tracking", "Monthly review"),
                        "Create a realistic monthly budget sheet with tracked expense categories.",
                        "Explain the zero-based or 50/30/20 budgeting framework and when to adjust it.", 25, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),
                skill("FIN_SAVING", Enums.SkillTreeCategory.FINANCE, "Saving & Emergency Fund", 1, List.of("FIN_BUDGETING"),
                        List.of("Emergency runway (3-6 mo)", "Automating savings", "High-liquidity separation"),
                        "Define a savings target plan and separate emergency vs goal buckets.",
                        "Why does an emergency fund sit in liquid low-risk accounts before investing?", 25, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),
                skill("FIN_LITERACY", Enums.SkillTreeCategory.FINANCE, "Financial Literacy", 2, List.of("FIN_SAVING"),
                        List.of("Inflation & compounding", "Interest & debt traps", "Taxes & net yield"),
                        "Calculate real inflation-adjusted returns and loan APR impact for two scenarios.",
                        "Explain compound interest and why high-APR consumer debt erodes wealth rapidly.", 35, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),
                skill("FIN_INVESTING", Enums.SkillTreeCategory.FINANCE, "Investing Fundamentals", 3, List.of("FIN_LITERACY"),
                        List.of("Asset classes & diversification", "Index funds vs single stocks", "Expense ratios"),
                        "Compare long-term diversified index investing vs concentrated speculation.",
                        "Why do fees, diversification, and time horizon dominate long-term returns?", 40, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),
                skill("FIN_RISK", Enums.SkillTreeCategory.FINANCE, "Risk Management", 3, List.of("FIN_INVESTING"),
                        List.of("Downside protection", "Insurance basics", "Avoiding scams & FOMO"),
                        "Assess risk tolerance, liquidity needs, and red flags of guaranteed-return schemes.",
                        "Explain systematic market risk vs unsystematic company risk.", 40, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),
                skill("FIN_PLANNING", Enums.SkillTreeCategory.FINANCE, "Financial Planning", 4, List.of("FIN_RISK"),
                        List.of("Multi-year milestones", "Career income growth", "Rebalancing cadence"),
                        "Draft a 1-year and 5-year milestone plan aligned with career readiness.",
                        "How should asset allocation evolve as goal timelines shorten?", 45, Enums.AttributeKey.FINANCIAL_KNOWLEDGE),

                // 8. Psychology
                skill("PSY_BEHAVIOUR", Enums.SkillTreeCategory.PSYCHOLOGY, "Human Behaviour", 1, List.of(),
                        List.of("Cue-routine-reward loops", "Intrinsic vs extrinsic motivation", "Environment design"),
                        "Audit one daily habit loop and redesign environmental friction.",
                        "How does environmental friction influence daily behavior more than willpower?", 25, Enums.AttributeKey.GENERAL_KNOWLEDGE),
                skill("PSY_BIASES", Enums.SkillTreeCategory.PSYCHOLOGY, "Cognitive Biases", 2, List.of("PSY_BEHAVIOUR"),
                        List.of("Confirmation bias", "Dunning-Kruger & planning fallacy", "Sunk cost fallacy"),
                        "Identify two cognitive biases in your recent estimates and add corrective checks.",
                        "How does the planning fallacy distort study/project deadlines and how do you counter it?", 35, Enums.AttributeKey.CRITICAL_THINKING),
                skill("PSY_DECISION", Enums.SkillTreeCategory.PSYCHOLOGY, "Decision-Making", 3, List.of("PSY_BIASES"),
                        List.of("Expected value & base rates", "Reversible vs irreversible decisions", "Pre-mortems"),
                        "Run a written pre-mortem on an upcoming academic or career milestone.",
                        "Compare reversible (two-way door) and irreversible (one-way door) decisions.", 40, Enums.AttributeKey.CRITICAL_THINKING),
                skill("PSY_EQ", Enums.SkillTreeCategory.PSYCHOLOGY, "Emotional Intelligence", 2, List.of("PSY_BEHAVIOUR"),
                        List.of("Self-awareness & triggers", "Stress regulation", "Empathy"),
                        "Log a high-stress situation and map trigger, response, and calmer alternative.",
                        "Explain how emotional regulation improves problem-solving under deadline stress.", 35, Enums.AttributeKey.EMOTIONAL_INTELLIGENCE),
                skill("PSY_SOCIAL", Enums.SkillTreeCategory.PSYCHOLOGY, "Social Psychology", 3, List.of("PSY_EQ"),
                        List.of("Social proof & authority", "Groupthink risks", "Constructive influence"),
                        "Analyze a group decision to spot conformity or groupthink signals.",
                        "How do psychological safety and devil's advocacy prevent groupthink?", 35, Enums.AttributeKey.EMOTIONAL_INTELLIGENCE),

                // 9. Productivity
                skill("PROD_HABITS", Enums.SkillTreeCategory.PRODUCTIVITY, "Habit Building", 1, List.of(),
                        List.of("Minimum viable habits", "Habit stacking", "Tracking honesty"),
                        "Complete and log a minimum-viable daily habit for 5 consecutive days.",
                        "Why does scaling down a habit on busy days protect long-term consistency?", 25, Enums.AttributeKey.CONSISTENCY),
                skill("PROD_DEEP_WORK", Enums.SkillTreeCategory.PRODUCTIVITY, "Deep Work", 2, List.of("PROD_HABITS"),
                        List.of("Distraction elimination", "90-minute focus blocks", "Cognitive recovery"),
                        "Execute two distraction-free 60+ minute sessions with concrete output.",
                        "Why does context-switching impose an attention residue cost?", 35, Enums.AttributeKey.CONCENTRATION),
                skill("PROD_TIME", Enums.SkillTreeCategory.PRODUCTIVITY, "Time Management", 1, List.of(),
                        List.of("Time blocking", "Priority triage (Eisenhower)", "Buffer sizing"),
                        "Plan a realistic day with time blocks and compare planned vs actual durations.",
                        "How do you prioritize competing deadlines when available time is constrained?", 25, Enums.AttributeKey.TIME_MANAGEMENT),
                skill("PROD_FOCUS", Enums.SkillTreeCategory.PRODUCTIVITY, "Focus Mastery", 2, List.of("PROD_TIME"),
                        List.of("Single-tasking", "Notification hygiene", "Energy-matched scheduling"),
                        "Eliminate top 3 digital distractions during study hours for 3 days.",
                        "Explain how matching hard tasks to peak energy hours raises output quality.", 30, Enums.AttributeKey.CONCENTRATION),
                skill("PROD_GOALS", Enums.SkillTreeCategory.PRODUCTIVITY, "Goal Setting", 2, List.of("PROD_TIME"),
                        List.of("Outcome vs process goals", "Measurable milestones", "Weekly calibration"),
                        "Break one long-term goal into weekly measurable milestones with evidence criteria.",
                        "Why do process-focused weekly milestones outperform vague long-term wishes?", 30, Enums.AttributeKey.DISCIPLINE),
                skill("PROD_CONSISTENCY", Enums.SkillTreeCategory.PRODUCTIVITY, "Consistency", 3, List.of("PROD_HABITS", "PROD_GOALS"),
                        List.of("Recovery after missed days", "Sustainable cadence", "Never miss twice rule"),
                        "Maintain verified mission completions across 7 active days with honest logs.",
                        "What strategy prevents a single missed day from collapsing a weekly routine?", 40, Enums.AttributeKey.CONSISTENCY),

                // 10. Personal Development
                skill("PD_DISCIPLINE", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Discipline", 2, List.of("PROD_HABITS"),
                        List.of("Executing when motivation dips", "Clear commitments", "Reducing decision fatigue"),
                        "Complete a difficult scheduled session without postponing and log evidence.",
                        "How do pre-commitments reduce reliance on fleeting motivation?", 35, Enums.AttributeKey.DISCIPLINE),
                skill("PD_CONFIDENCE", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Confidence", 2, List.of("COMM_ENGLISH", "PD_DISCIPLINE"),
                        List.of("Evidence-backed self-efficacy", "Iterative shipping", "Reframing failure"),
                        "Ship or present a real project milestone despite initial uncertainty.",
                        "Why is genuine confidence built on verifiable competence rather than hype?", 30, Enums.AttributeKey.CAREER_READINESS),
                skill("PD_CRITICAL", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Critical Thinking", 2, List.of("PSY_BIASES"),
                        List.of("First-principles questioning", "Evidence verification", "Steel-manning"),
                        "Evaluate two competing technical approaches by listing verified pros/cons.",
                        "How do you verify a technical claim before adopting it in production?", 35, Enums.AttributeKey.CRITICAL_THINKING),
                skill("PD_ADAPTABILITY", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Adaptability", 3, List.of("PD_CRITICAL"),
                        List.of("Rapid tool learning", "Plan adjustment on feedback", "Resilience"),
                        "Recover from a blocked approach by documenting pivot and root cause.",
                        "Describe how you adapt a study or project roadmap when a prerequisite turns out missing.", 35, Enums.AttributeKey.EMOTIONAL_INTELLIGENCE),
                skill("PD_LEADERSHIP", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Leadership", 4, List.of("COMM_TEAMWORK", "PD_CONFIDENCE"),
                        List.of("Ownership & accountability", "Unblocking teammates", "Clear vision"),
                        "Coordinate a project sprint or peer study session with clear ownership.",
                        "What differentiates ownership-driven leadership from micromanagement?", 45, Enums.AttributeKey.CAREER_READINESS),
                skill("PD_PROBLEM_SOLVING", Enums.SkillTreeCategory.PERSONAL_DEVELOPMENT, "Applied Problem-Solving", 3, List.of("PD_CRITICAL", "PROD_DEEP_WORK"),
                        List.of("Root-cause analysis (5 Whys)", "Decomposition", "Constraint-driven execution"),
                        "Decompose a real-world personal or technical bottleneck and verify the fix.",
                        "Walk through breaking down an ambiguous real-world problem into testable parts.", 40, Enums.AttributeKey.PROBLEM_SOLVING),

                // 11. Knowledge Tree (Government Exam Core)
                skill("KN_GS_FOUNDATION", Enums.SkillTreeCategory.KNOWLEDGE, "General Studies", 1, List.of(),
                        List.of("NCERT Foundation", "Static GS Notes", "Unit-wise revision"),
                        "Complete and summarize 1 General Studies core unit with self-test notes.",
                        "Summarize the core constitutional or historical framework from your GS unit.", 25, Enums.AttributeKey.GENERAL_STUDIES),
                skill("KN_INDIAN_POLITY", Enums.SkillTreeCategory.KNOWLEDGE, "Indian Polity", 2, List.of("KN_GS_FOUNDATION"),
                        List.of("Constitutional Articles", "Parliament & Federalism", "Panchayati Raj"),
                        "Solve 25 Indian Polity previous-year questions and log accuracy.",
                        "Explain separation of powers and constitutional remedies in India.", 30, Enums.AttributeKey.GENERAL_STUDIES),
                skill("KN_HISTORY_ECONOMY", Enums.SkillTreeCategory.KNOWLEDGE, "Indian History & Economy", 2, List.of("KN_GS_FOUNDATION"),
                        List.of("Freedom Movement", "Five-Year Plans & Fiscal Policy", "RBI Monetary Tools"),
                        "Prepare a comparative revision sheet on Modern History & Indian Economy.",
                        "Contrast fiscal policy tools with RBI monetary policy instruments.", 30, Enums.AttributeKey.GENERAL_KNOWLEDGE),
                skill("KN_CURRENT_AFFAIRS", Enums.SkillTreeCategory.KNOWLEDGE, "Current Affairs", 2, List.of("KN_GS_FOUNDATION"),
                        List.of("Daily editorial notes", "National & State schemes", "Monthly recap"),
                        "Compile 7 consecutive days of verified Current Affairs bullet notes.",
                        "Summarize two recent national or state policy initiatives and their impact.", 25, Enums.AttributeKey.CURRENT_AFFAIRS),

                // 12. Tamil Nadu Tree (TNPSC / TNUSRB Priority)
                skill("TN_HISTORY", Enums.SkillTreeCategory.TAMIL_NADU, "Tamil Nadu History", 1, List.of(),
                        List.of("Sangam Age", "Social Reform Movements", "Freedom Fighters of TN"),
                        "Complete a unit on Tamil Nadu History & Heritage with 15 practice questions.",
                        "Describe key social reform movements in 19th–20th century Tamil Nadu.", 25, Enums.AttributeKey.GENERAL_STUDIES),
                skill("TN_TAMIL_LANG", Enums.SkillTreeCategory.TAMIL_NADU, "Tamil Literature & Grammar", 1, List.of(),
                        List.of("Ilakkanam Basics", "Thirukkural & Sangam Literature", "Comprehension accuracy"),
                        "Complete a Tamil Grammar & Literature practice set and record your score.",
                        "Explain the structure of Ezhuthu, Sol, and Porul in Tamil grammar.", 30, Enums.AttributeKey.TAMIL_LANGUAGE),
                skill("TN_ADMIN_GEO", Enums.SkillTreeCategory.TAMIL_NADU, "Tamil Nadu Administration & Geography", 2, List.of("TN_HISTORY"),
                        List.of("Unit 9 Development Administration", "TN Rivers & Climate", "State Welfare Schemes"),
                        "Map Tamil Nadu districts, rivers, and flagship governance schemes.",
                        "Explain key drivers of Tamil Nadu's industrial and social development indicators.", 30, Enums.AttributeKey.GENERAL_STUDIES),

                // 13. Aptitude Tree
                skill("APT_ARITHMETIC", Enums.SkillTreeCategory.APTITUDE, "Arithmetic & Quantitative Aptitude", 1, List.of(),
                        List.of("Percentages & Ratios", "Time, Work & Speed", "Compound Interest"),
                        "Solve 25 timed quantitative aptitude problems and record accuracy.",
                        "How do you optimize ratio-based shortcuts for Time & Work problems?", 30, Enums.AttributeKey.QUANTITATIVE_APTITUDE),
                skill("APT_REASONING", Enums.SkillTreeCategory.APTITUDE, "Logical Reasoning & Mental Ability", 2, List.of("APT_ARITHMETIC"),
                        List.of("Syllogisms & Seating", "Number Series & Coding", "Data Interpretation"),
                        "Complete a 20-question Mental Ability & DI timed drill.",
                        "Explain how you eliminate false assumptions in syllogism questions.", 30, Enums.AttributeKey.MENTAL_ABILITY),

                // 14. Physical Tree
                skill("PHY_STRENGTH_CORE", Enums.SkillTreeCategory.PHYSICAL, "Strength & Bodyweight Conditioning", 1, List.of(),
                        List.of("Proper push-up & squat form", "Core plank bracing", "Progressive volume"),
                        "Log 3 readiness-matched strength sessions safely in Physical Status.",
                        "Why does progressive overload require form control and rest days?", 25, Enums.AttributeKey.STRENGTH),
                skill("PHY_ENDURANCE_RUN", Enums.SkillTreeCategory.PHYSICAL, "Endurance, Running & Recovery", 2, List.of("PHY_STRENGTH_CORE"),
                        List.of("Aerobic base pacing", "Mobility warm-ups", "Recovery & sleep tracking"),
                        "Log walking/running distance and post-workout mobility recovery.",
                        "How do recovery intervals prevent overtraining injuries?", 30, Enums.AttributeKey.ENDURANCE)
        );

        for (SkillCatalog item : skills) {
            if (skillCatalogRepository.findByCode(item.getCode()).isEmpty()) {
                skillCatalogRepository.save(item);
            }
        }
    }

    private SkillCatalog skill(String code,
                               Enums.SkillTreeCategory tree,
                               String name,
                               int tier,
                               List<String> prerequisites,
                               List<String> milestones,
                               String challenge,
                               String assessmentQuestion,
                               long xpReward,
                               Enums.AttributeKey attr) {
        SkillCatalog s = new SkillCatalog();
        s.setCode(code);
        s.setTreeCategory(tree);
        s.setName(name);
        s.setDescription("Build verified mastery in " + name + " through structured milestones and practical assessment.");
        s.setTier(tier);
        s.setPrerequisites(prerequisites);
        s.setLearningMilestones(milestones);
        s.setPracticalChallenge(challenge);
        s.setAssessmentQuestion(assessmentQuestion);
        s.setAssessmentCriteria("Provide concrete completion evidence and a clear, accurate technical/applied answer.");
        s.setXpReward(xpReward);
        s.setTargetAttribute(attr);
        return s;
    }

    public void seedAchievements() {
        List<AchievementCatalog> catalog = List.of(
                ach("FIRST_BLOOD_QUEST", "First Verified Quest", "Complete your very first mission with genuine evidence.",
                        Enums.AchievementCategory.PERSONAL_DEVELOPMENT, Enums.AchievementRarity.COMMON, "Sword",
                        "Complete 1 verified mission", "MISSIONS_COMPLETED", 1),
                ach("SCHOLAR_INITIATE", "Scholar Initiate", "Complete 3 academic, assignment, or study missions.",
                        Enums.AchievementCategory.ACADEMIC, Enums.AchievementRarity.UNCOMMON, "BookOpen",
                        "Complete 3 academic/study XP transactions", "CATEGORY_STUDY", 3),
                ach("CODE_FORGE", "Code Forge", "Submit evidence for 3 verified programming challenges.",
                        Enums.AchievementCategory.PROGRAMMING, Enums.AchievementRarity.UNCOMMON, "Code2",
                        "Complete 3 programming XP transactions", "CATEGORY_PROGRAMMING", 3),
                ach("ARCHITECT_MILESTONE", "System Architect", "Ship a verified project feature or major project milestone.",
                        Enums.AchievementCategory.PROJECT, Enums.AchievementRarity.RARE, "Layers",
                        "Complete 2 project XP transactions", "CATEGORY_PROJECT", 2),
                ach("SENTINEL_DEFENDER", "Cyber Sentinel", "Complete verified cybersecurity laboratories in safe environments.",
                        Enums.AchievementCategory.CYBERSECURITY, Enums.AchievementRarity.RARE, "ShieldCheck",
                        "Complete 2 cybersecurity XP transactions", "CATEGORY_CYBERSECURITY", 2),
                ach("AI_PIONEER", "AI/ML Pioneer", "Unlock an AI/ML skill node with practical evidence.",
                        Enums.AchievementCategory.AI_ML, Enums.AchievementRarity.RARE, "Cpu",
                        "Unlock 1 AI/ML skill node", "AI_SKILLS_UNLOCKED", 1),
                ach("CAREER_VANGUARD", "Career Vanguard", "Complete a mock interview or major career milestone.",
                        Enums.AchievementCategory.CAREER, Enums.AchievementRarity.EPIC, "Briefcase",
                        "Complete 2 career or interview XP transactions", "CATEGORY_CAREER", 2),
                ach("ORATOR_VOICE", "Clear Orator", "Deliver a verified presentation or communication milestone.",
                        Enums.AchievementCategory.COMMUNICATION, Enums.AchievementRarity.UNCOMMON, "Mic",
                        "Complete 1 presentation or communication skill", "CATEGORY_COMMUNICATION", 1),
                ach("IRON_FOUNDATION", "Iron Foundation", "Complete 3 readiness-matched workout missions safely.",
                        Enums.AchievementCategory.FITNESS, Enums.AchievementRarity.UNCOMMON, "Dumbbell",
                        "Complete 3 workout sessions", "WORKOUTS_COMPLETED", 3),
                ach("UNBROKEN_STREAK_7", "7-Day Relentless Streak", "Earn verified XP across a 7-day active streak.",
                        Enums.AchievementCategory.CONSISTENCY, Enums.AchievementRarity.EPIC, "Flame",
                        "Reach a 7-day streak", "STREAK_DAYS", 7),
                ach("SKILLED_ASCENT", "Tier II Ascendant", "Reach Level 6 (Learner rank) through verified XP.",
                        Enums.AchievementCategory.PERSONAL_DEVELOPMENT, Enums.AchievementRarity.RARE, "Crown",
                        "Reach Level 6", "LEVEL_REACHED", 6),
                ach("MASTER_POLYGLOT", "Skill Tree Explorer", "Unlock at least 5 verified skills across the skill trees.",
                        Enums.AchievementCategory.PERSONAL_DEVELOPMENT, Enums.AchievementRarity.LEGENDARY, "Sparkles",
                        "Unlock 5 verified skills", "SKILLS_UNLOCKED", 5),
                ach("GOV_EXAM_FIRST_MOCK", "First Mock Test", "Record your first verified examination practice or mock milestone.",
                        Enums.AchievementCategory.GOVERNMENT_EXAM, Enums.AchievementRarity.UNCOMMON, "FileCheck",
                        "Complete 5 verified study/exam missions", "MISSIONS_COMPLETED", 5),
                ach("CONSISTENCY_30_DAY", "Thirty-Day Consistency", "Maintain verified daily XP across a 30-day streak.",
                        Enums.AchievementCategory.CONSISTENCY, Enums.AchievementRarity.LEGENDARY, "Flame",
                        "Reach a 30-day streak", "STREAK_DAYS", 30)
        );

        for (AchievementCatalog item : catalog) {
            if (achievementCatalogRepository.findByCode(item.getCode()).isEmpty()) {
                achievementCatalogRepository.save(item);
            }
        }
    }

    private AchievementCatalog ach(String code, String name, String desc,
                                   Enums.AchievementCategory category,
                                   Enums.AchievementRarity rarity,
                                   String icon, String conditionText,
                                   String conditionType, long threshold) {
        AchievementCatalog a = new AchievementCatalog();
        a.setCode(code);
        a.setName(name);
        a.setDescription(desc);
        a.setCategory(category);
        a.setRarity(rarity);
        a.setIcon(icon);
        a.setUnlockCondition(conditionText);
        a.setConditionType(conditionType);
        a.setConditionThreshold(threshold);
        return a;
    }
}
