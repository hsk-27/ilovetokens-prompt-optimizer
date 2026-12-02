-- ============================================================================
-- ILOVETOKENS SEED DATA - REAL-WORLD BLOATED PROMPT SCENARIOS
-- ============================================================================

DELETE FROM prompt_templates;
DELETE FROM compression_rules;

-- Template 1: Bloated Enterprise System Prompt
INSERT INTO prompt_templates (template_id, title, category, description, raw_prompt) VALUES
('TEMP-01', 'Bloated AI Coding Assistant System Prompt', 'SYSTEM_PROMPT', 'Heavy enterprise system prompt with repetitive persona rules and polite instructions.',
'Hello! You are an advanced, helpful, and highly intelligent artificial intelligence coding assistant designed to assist professional software engineers. Please kindly note that it is extremely important for you to always provide high-quality code. As an AI assistant, you should always be polite, respectful, and friendly in all of your communications. 

In order to ensure that the code is of the highest possible quality, please make sure that you follow best practices at all times. When writing code in Java, Spring Boot, or Python, please ensure that you include proper comments and documentation. It is also very crucial to ensure that all variables are named cleanly and clearly.

Under no circumstances should you ever output broken syntax. Furthermore, please be so kind as to make sure that you write modular functions. Always remember that the user relies on your answers for mission-critical software engineering tasks. If you understand these instructions, please provide direct, clean code without any conversational apologies or unnecessary pleasantries.');

-- Template 2: Noisy RAG Knowledge Base Context
INSERT INTO prompt_templates (template_id, title, category, description, raw_prompt) VALUES
('TEMP-02', 'Redundant RAG Documentation Context', 'RAG_CONTEXT', 'Retrieved vector chunks containing repetitive boilerplate, headers, and fluff.',
'--- DOCUMENTATION CHUNK 1 ---
Welcome to the Official API Documentation for Spring Boot Microservices. In this section, we will explain how authentication works. Authentication is the process of verifying who a user is. When a client makes a request to a protected endpoint, it is required that the client sends a Bearer token in the Authorization header. 

The Bearer token must be a valid JSON Web Token (JWT) signed with the RS256 algorithm. If the token is missing, the server will return an HTTP 401 Unauthorized response. If the token has expired, the server will also return an HTTP 401 Unauthorized response. 

--- DOCUMENTATION CHUNK 2 ---
Welcome back to the API Documentation for Spring Boot Microservices. As stated in the previous section, clients must send an Authorization header with a Bearer token. The token format is Authorization: Bearer <token>. All tokens are signed with the RS256 algorithm. In the next section, we will discuss rate limiting and token bucket filters.');

-- Template 3: Verbose User Engineering Query
INSERT INTO prompt_templates (template_id, title, category, description, raw_prompt) VALUES
('TEMP-03', 'Verbose Developer Bug Report & Query', 'DEV_TASK', 'User prompt packed with conversational pleasantries and repetitive explanations.',
'Hi there! Hope you are having a wonderful day. I am currently working on my computer and I am trying to build a backend service using Java and PostgreSQL. I was wondering if you could please help me with a bug that I am facing. 

Basically, whenever I try to execute an atomic fund transfer between two accounts, my database is throwing a concurrent modification lock conflict. I am really confused about why this is happening. Could you please take a look at this problem and kindly explain to me step-by-step how I can resolve this issue using proper row-level locking or optimistic locking? Please provide an example in Java Spring Boot with JPA.');

-- Template 4: Code-Heavy Spring Security Architecture Review
INSERT INTO prompt_templates (template_id, title, category, description, raw_prompt) VALUES
('TEMP-04', 'Comment-Heavy Java Spring Security Review', 'CODE_REVIEW', 'Code review prompt filled with multi-line docstrings, inline comments, and redundant spacing.',
'Please perform a rigorous security audit and vulnerability assessment on the following Java Spring Boot Security configuration class:

```java
/**
 * SecurityConfiguration.java
 * Author: Enterprise Team
 * Date: 2026-03-15
 * Description: Configures HTTP security filter chain and authorization rules.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Inject custom JWT authentication filter
    @Autowired
    private JwtAuthFilter jwtAuthFilter;

    /**
     * Configures the main security filter chain for all endpoints.
     * @param http the HttpSecurity builder instance
     * @return the built SecurityFilterChain
     * @throws Exception in case of configuration errors
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Disable CSRF for stateless REST microservices
        http.csrf(csrf -> csrf.disable());

        // Configure session management as stateless
        http.sessionManagement(session -> 
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
        );

        // Define authorization rules per endpoint
        http.authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/auth/**", "/actuator/health").permitAll()
            .anyRequest().authenticated()
        );

        return http.build();
    }
}
```

Identify any potential authentication bypasses, CORS misconfigurations, or CSRF implications.');

-- Template 5: Few-Shot Entity Extraction with Redundant Examples
INSERT INTO prompt_templates (template_id, title, category, description, raw_prompt) VALUES
('TEMP-05', 'Bloated Few-Shot Data Extraction Task', 'FEW_SHOT', 'Prompt with 5 repetitive few-shot examples where 2 exemplars are mathematically sufficient.',
'Classify the sentiment and extract key named entities from user feedback.

Input: "The checkout service crashed while paying with Visa."
Output: {"sentiment": "NEGATIVE", "entity": "checkout service", "payment_method": "Visa"}

Input: "Loving the new virtual thread latency improvements in Java 23!"
Output: {"sentiment": "POSITIVE", "entity": "Java 23", "feature": "virtual threads"}

Input: "Unable to connect to PostgreSQL database replica on port 5432."
Output: {"sentiment": "NEGATIVE", "entity": "PostgreSQL", "port": 5432}

Input: "Quick delivery and seamless Stripe checkout experience."
Output: {"sentiment": "POSITIVE", "entity": "Stripe", "experience": "seamless"}

Input: "Database migration script failed with duplicate foreign key constraint."
Output: {"sentiment": "NEGATIVE", "entity": "Database migration", "error": "duplicate foreign key"}

Input: "The Redis caching layer cut our average API response time from 180ms down to 12ms."
Output:');

-- Compression Rules
INSERT INTO compression_rules (category, pattern, token_weight_estimate) VALUES
('CONVERSATIONAL_FLUFF', 'please kindly note that', 4),
('CONVERSATIONAL_FLUFF', 'as an ai language model', 5),
('CONVERSATIONAL_FLUFF', 'it is extremely important for you to', 7),
('CONVERSATIONAL_FLUFF', 'could you please be so kind as to', 8),
('CONVERSATIONAL_FLUFF', 'in order to ensure that', 5),
('CONVERSATIONAL_FLUFF', 'for the purpose of', 4),
('CONVERSATIONAL_FLUFF', 'hope you are having a wonderful day', 7),
('CONVERSATIONAL_FLUFF', 'i was wondering if you could please', 7),
('REDUNDANT_DIRECTIVE', 'at all times', 3),
('REDUNDANT_DIRECTIVE', 'under no circumstances should you ever', 6);
