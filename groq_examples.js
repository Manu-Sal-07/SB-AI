// groq_examples.js
//
// To run this, you need to install the groq-sdk:
// npm install groq-sdk
//
// Make sure to set your GROQ_API_KEY in your environment variables.

const Groq = require('groq-sdk');

const groq = new Groq({
    apiKey: process.env.GROQ_API_KEY,
});

// --- 1. Chat Completion Example ---
async function runChatCompletion() {
    console.log('--- Running Chat Completion Example ---');
    const completion = await groq.chat.completions.create({
        messages: [
            {
                role: 'system',
                content: 'You are a helpful assistant.',
            },
            {
                role: 'user',
                content: 'Explain the importance of low-latency LLMs',
            },
        ],
        model: 'llama3-8b-8192', // Or 'mixtral-8x7b-32768'
        temperature: 0.5,
        max_tokens: 1024,
        top_p: 1,
        stream: false,
    });

    console.log('Chat Response:', completion.choices[0].message.content);
}

// --- 2. Quiz Generation Example ---
async function generateQuiz() {
    console.log('\n--- Running Quiz Generation Example ---');
    
    const quizGenerationPrompt = `
    You are a quiz generation expert. Based ONLY on the provided micro-plan content, create a multiple-choice quiz with 5 questions.
    You MUST return the quiz as a valid JSON object.

    The JSON object should have a single key "quiz" which contains an array of questions.
    Each object in the array represents one quiz question and must have the following structure:
    {
      "question": "string",
      "options": ["string", "string", "string", "string"],
      "answer": "string" (must be one of the options),
      "explanation": "string"
    }

    Do not use any external information. Ensure the output is ONLY the JSON object.`;

    const microPlanContent = `Task Title: Introduction to JavaScript Arrays
Description: Learn how to declare arrays, access elements using an index, and use the push() and pop() methods.`;

    const completion = await groq.chat.completions.create({
        messages: [
            { role: 'system', content: quizGenerationPrompt },
            { role: 'user', content: microPlanContent },
        ],
        model: 'llama-3.1-70b-versatile',
        temperature: 0.6,
        response_format: { type: 'json_object' },
    });

    const quiz = JSON.parse(completion.choices[0].message.content);
    console.log('Generated Quiz:', JSON.stringify(quiz, null, 2));
}

// --- 3. RAG Query Example ---
// Note: Embedding generation is typically done using a separate library like
// '@xenova/transformers' or by calling an embedding API endpoint.
// Groq does not provide an embedding model directly.
// This example simulates the final step of a RAG query.

async function runRagQuery() {
    console.log('\n--- Running RAG Query Example ---');

    const ragSystemPrompt = `
    You are a helpful study assistant. You must answer the user's question based ONLY on the provided <study-material>.
    Do not use any external knowledge.
    If the user asks a question that cannot be answered from the <study-material>, you MUST respond with the exact phrase:
    'I can answer this only after it appears in your study plan.'
    Never hallucinate or make up information.`;

    // This context would be retrieved from a vector database like ChromaDB or Supabase.
    const retrievedContext = `
    <study-material>
    Document 1: Title: JavaScript Arrays
    Details: An array is a special variable, which can hold more than one value at a time. You declare an array with const arr = [].

    Document 2: Title: Accessing Array Elements
    Details: You access an array element by referring to the index number. The first element has index 0. Example: arr[0].

    Document 3: Title: Array Methods
    Details: The push() method adds a new element to an array (at the end). The pop() method removes the last element from an array.
    </study-material>
    `;

    const userQuery = "How do I add an item to an array in JavaScript?";

    const completion = await groq.chat.completions.create({
        messages: [
            { role: 'system', content: ragSystemPrompt },
            { role: 'user', content: `${retrievedContext}\n\nUser Question: ${userQuery}` },
        ],
        model: 'llama3-8b-8192',
        temperature: 0.2,
    });

    console.log('RAG Response:', completion.choices[0].message.content);
}


// --- Main Execution ---
async function main() {
    await runChatCompletion();
    await generateQuiz();
    await runRagQuery();
}

main().catch(console.error);
