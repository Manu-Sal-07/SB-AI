
import os
import json
from dotenv import load_dotenv
from flask import Flask, request, jsonify
from groq import Groq
import chromadb
from chromadb.utils import embedding_functions

# --- 1. INITIALIZATION ---
load_dotenv()

app = Flask(__name__)

# Initialize Groq Client
try:
    groq_api_key = os.getenv("GROQ_API_KEY")
    if not groq_api_key:
        raise ValueError("GROQ_API_KEY not found.")
    groq_client = Groq(api_key=groq_api_key)
    # Primary chat model (always try this first)
    LLM_MODEL = "llama-3.1-8b-instant"
    # Fallback chat model
    LLM_FALLBACK = "llama-3.1-70b-versatile"
    # Embedding model to ALWAYS use
    GROQ_EMBEDDING_MODEL = "nomic-embed-text"
except Exception as e:
    print(f"Error initializing Groq client: {e}")
    groq_client = None

# Helper: robust Groq chat completion with model fallbacks
def groq_chat_with_fallback(messages, temperature=0.3):
    """Try Groq chat with primary model then fallback model.

    Returns tuple (response_text, model_used).
    Raises the last exception if both fail.
    """
    if groq_client is None:
        raise RuntimeError("Groq client not initialized")

    candidate_models = [LLM_MODEL, LLM_FALLBACK]
    last_exc = None
    for mdl in candidate_models:
        try:
            resp = groq_client.chat.completions.create(messages=messages, model=mdl, temperature=temperature)
            # Extract assistant content robustly
            text = None
            try:
                text = resp.choices[0].message.content
            except Exception:
                # dict-like fallback
                resp_choices = getattr(resp, 'choices', None) or resp.get('choices')
                if resp_choices and len(resp_choices) > 0:
                    text = resp_choices[0].get('message', {}).get('content') if isinstance(resp_choices[0], dict) else None

            if text is None:
                raise RuntimeError(f"Groq chat returned no content for model={mdl}")

            print(f"Groq chat completion succeeded with model={mdl}")
            return text, mdl
        except Exception as e:
            last_exc = e
            print(f"Groq chat attempt failed for model={mdl}: {e}")
            continue

    # Exhausted candidates
    raise last_exc

# Initialize ChromaDB Client (PersistentClient)
try:
    # Use new PersistentClient API
    chroma_client = chromadb.PersistentClient(path="./chroma_db")

    # Using a sentence-transformer model that runs on-device
    sentence_transformer_ef = embedding_functions.SentenceTransformerEmbeddingFunction(model_name="all-MiniLM-L6-v2")

    print("ChromaDB persistent client initialized successfully.")
    try:
        print("Available collections:", chroma_client.list_collections())
    except Exception:
        print("Available collections: (failed to list)")
except Exception as e:
    print(f"Error initializing persistent ChromaDB client: {e}")
    chroma_client = None

# --- 2. API ENDPOINTS ---

@app.route('/health', methods=['GET'])
def health_check():
    """Check if the server is running and Groq is initialized."""
    return jsonify({
        "status": "ok",
        "groq_initialized": groq_client is not None,
        "chroma_initialized": chroma_client is not None
    })

@app.route('/generate-structured-study-plan', methods=['POST'])
def generate_structured_study_plan():
    if not groq_client:
        return jsonify({"error": "Groq client not initialized."}), 500
    
    data = request.get_json()
    if not data or 'prompt' not in data:
        return jsonify({"error": "Missing 'prompt' in request body"}), 400

    user_prompt = data['prompt']
    
    system_prompt = """
    You are an expert AI assistant. Your task is to generate a detailed, day-by-day study plan based on the user's request.
    The plan should be broken down into micro-tasks.
    You MUST return the plan as a valid JSON array.

    Return ONLY a valid JSON array with no explanation, no markdown, no text before or after. No code fences.

    Each object in the array represents one micro-task and must have the following structure:
    {
      "taskId": "string",
      "taskTitle": "string",
      "description": "string",
      "isCompleted": false,
      "completedAt": null,
      "order": integer,
      "day": integer
    }
    """
    try:
        print(f"Generating study plan for prompt: {user_prompt[:100]}...")
        # Use robust wrapper to handle missing models by trying fallbacks
        try:
            response_content, used_model = groq_chat_with_fallback(
                messages=[
                    {"role": "system", "content": system_prompt},
                    {"role": "user", "content": user_prompt}
                ],
                temperature=0.3,
            )
        except Exception as e:
            print(f"Error in generate_structured_study_plan: {e}")
            return jsonify({"error": f"LLM error: {e}"}), 500
        print(f"Response from Groq: {response_content[:200]}...")
        
        # Cleanup for JSON parsing
        cleaned_response = response_content.strip()
        cleaned_response = cleaned_response.replace("```json", "").replace("```", "").strip()

        response_json = json.loads(cleaned_response)
        
        # Extract the array from the response - could be in various keys
        plan_array = None
        if isinstance(response_json, list):
            plan_array = response_json
        else:
            # Try to find a list in the response object
            plan_array = next((value for value in response_json.values() if isinstance(value, list)), None)
        
        if plan_array is None:
            print("Failed to extract plan array from response")
            return jsonify({"error": "Failed to extract study plan array from LLM response."}), 500
        
        print(f"Successfully generated {len(plan_array)} tasks")
        # Return the array directly, not wrapped
        return jsonify(plan_array)
    except Exception as e:
        print(f"Error in generate_structured_study_plan: {str(e)}")
        import traceback
        traceback.print_exc()
        return jsonify({"error": f"An error occurred: {str(e)}"}), 500

def extract_json_safe(text: str) -> str:
    """Extract the first well-formed JSON object or array from text."""
    import json, re

    if not text or not isinstance(text, str):
        raise ValueError("Empty text provided for JSON extraction")

    raw = text.strip()
    raw = re.sub(r"```json", "", raw, flags=re.IGNORECASE)
    raw = raw.replace("```", "").strip()

    # Find first '{' or '['
    first = None
    for i, ch in enumerate(raw):
        if ch in ('{', '['):
            first = i
            break

    if first is None:
        raise ValueError("No JSON start detected")

    # Use bracket balancing
    stack = []
    pairs = {'{': '}', '[': ']'}
    start = first
    for i in range(start, len(raw)):
        ch = raw[i]
        if ch in pairs:
            stack.append(ch)
        elif ch in pairs.values():
            if not stack:
                continue
            opening = stack.pop()
            if pairs[opening] != ch:
                continue
            if not stack:
                candidate = raw[start:i+1]
                json.loads(candidate)  # validate
                return candidate

    raise ValueError("JSON block not properly closed")

@app.route('/generate-quiz', methods=['POST'])
def generate_quiz():
    if not groq_client:
        return jsonify({"error": "Groq client not initialized."}), 500

    data = request.get_json()
    if not data or 'task_title' not in data or 'task_description' not in data:
        return jsonify({"error": "Missing 'task_title' or 'task_description'"}), 400

    task_title = data['task_title']
    task_description = data['task_description']

    system_prompt = """
You are a quiz generation system.
Return ONLY a valid JSON array of questions.
NO text, NO explanation, NO markdown, NO prose.
Each question MUST be:

{
  "question": "string",
  "options": ["A", "B", "C", "D"],
  "answer": "A"
}

RETURN ONLY JSON ARRAY.
"""

    user_prompt = f"""
Generate a quiz for:

Title: {task_title}
Description: {task_description}
"""

    try:
        response_text, used_model = groq_chat_with_fallback(
            messages=[
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt}
            ],
            temperature=0.3
        )

        # sanitize
        cleaned = response_text.strip()
        cleaned = cleaned.replace("```json", "").replace("```", "").strip()

        # Extract FIRST valid JSON ONLY
        json_text = extract_json_safe(cleaned)

        quiz_array = json.loads(json_text)

        if not isinstance(quiz_array, list):
            return jsonify({"error": "Model did not return a list"}), 500

        return jsonify(quiz_array)

    except Exception as e:
        print("Quiz parsing failed:", e)
        print("Raw model output:")
        print(response_text)
        return jsonify({"error": "Quiz generation failed"}), 500



@app.route('/prepare-rag-context', methods=['POST'])
def prepare_rag_context():
    """
    Creates a ChromaDB collection for a study plan and populates it with task data.
    """
    if not chroma_client:
        return jsonify({"error": "ChromaDB client not initialized."}), 500

    data = request.get_json()
    # Accept either 'planId' (explicit) or 'id' (serialized StudyPlan.id)
    if not data:
        return jsonify({"error": "Missing request body"}), 400

    plan_id = data.get('planId') or data.get('id')
    tasks = data.get('tasks')
    if not plan_id or not tasks:
        return jsonify({"error": "Missing 'planId'/'id' or 'tasks' in request body"}), 400

    try:
        # Create a collection for the study plan. Naming convention is important.
        # The collection is created with the specified embedding function.
        collection = chroma_client.get_or_create_collection(
            name=f"plan_{plan_id}",
            embedding_function=sentence_transformer_ef
        )

        documents = []
        metadatas = []
        ids = []
        for task in tasks:
            # Each task becomes a document in the vector store.
            documents.append(f"Title: {task['taskTitle']}\nDetails: {task['description']}")
            metadatas.append({"day": task['day'], "order": task['order']})
            ids.append(str(task['taskId']))

        # Try to compute embeddings for the documents using Groq (nomic-embed-text)
        # so stored vectors are consistent with query-time embeddings. If this fails,
        # fall back to letting Chroma compute embeddings using the configured embedding function.
        embeddings_list = None
        try:
            emb_resp = groq_client.embeddings.create(input=documents, model=GROQ_EMBEDDING_MODEL)
            data_list = getattr(emb_resp, 'data') if hasattr(emb_resp, 'data') else emb_resp.get('data')
            if data_list:
                embeddings_list = []
                for item in data_list:
                    emb = item.get('embedding') if isinstance(item, dict) else getattr(item, 'embedding', None)
                    embeddings_list.append(emb)
        except Exception as e:
            print(f"Warning: Groq embeddings.create failed for documents with model '{GROQ_EMBEDDING_MODEL}': {e}")

        # Add documents to the collection; include embeddings when we successfully computed them.
        if embeddings_list and len(embeddings_list) == len(documents):
            collection.add(documents=documents, metadatas=metadatas, ids=ids, embeddings=embeddings_list)
        else:
            collection.add(documents=documents, metadatas=metadatas, ids=ids)

        # PersistentClient persists data to disk automatically; no explicit persist call required.

        try:
            count = collection.count()
        except Exception:
            count = None
        print(f"Successfully prepared context for planId: {plan_id}. Collection document count={count}")
        return jsonify({"message": f"Context prepared for plan {plan_id}", "count": count}), 200

    except Exception as e:
        print(f"Error preparing RAG context: {e}")
        return jsonify({"error": f"An error occurred: {e}"}), 500


@app.route('/chat-rag', methods=['POST'])
def chat_rag():
    """
    Handles a chat query using the RAG system.
    """
    if not groq_client or not chroma_client:
        return jsonify({"error": "A required client (Groq/ChromaDB) is not initialized."}), 500

    data = request.get_json()
    if not data:
        return jsonify({"error": "Missing request body"}), 400
    plan_id = data.get('planId') or data.get('id')
    user_query = data.get('query')
    if not plan_id or not user_query:
        return jsonify({"error": "Missing 'planId'/'id' or 'query' in request body"}), 400

    try:
        # Get the collection for the study plan. If it doesn't exist return helpful error.
        try:
            collection = chroma_client.get_collection(name=f"plan_{plan_id}")
        except Exception as e:
            print(f"Chroma collection for plan_{plan_id} not found or error: {e}")
            return jsonify({"error": "RAG context not found for requested plan. Please prepare RAG context and try again."}), 404

        # Compute the query embedding via Groq using the required embedding model (nomic-embed-text).
        query_embedding = None
        try:
            emb_resp = groq_client.embeddings.create(input=[user_query], model=GROQ_EMBEDDING_MODEL)
            data_list = getattr(emb_resp, 'data') if hasattr(emb_resp, 'data') else emb_resp.get('data')
            if data_list and len(data_list) > 0:
                query_embedding = data_list[0].get('embedding') if isinstance(data_list[0], dict) else getattr(data_list[0], 'embedding', None)
        except Exception as e:
            print(f"Warning: Groq embeddings.create failed for query with model '{GROQ_EMBEDDING_MODEL}': {e}")
            query_embedding = None

        # Query the collection using embeddings if available, otherwise fall back to text query which uses the collection's embedding function.
        # 'ids' is not a valid include value for some chroma-client versions; request documents/metadatas/distances instead
        include_items = ['documents', 'metadatas', 'distances']
        if query_embedding:
            results = collection.query(query_embeddings=[query_embedding], n_results=5, include=include_items)
        else:
            results = collection.query(query_texts=[user_query], n_results=5, include=include_items)

        # Validate returned structure
        ids = []
        documents = []
        metadatas = []
        # Preferred shape: values are lists-of-lists for batched queries
        try:
            documents = results.get('documents', [[]])[0]
            metadatas = results.get('metadatas', [[]])[0]
        except Exception:
            documents = results.get('documents') or []
            metadatas = results.get('metadatas') or []

        # Extract ids robustly: some chroma clients return 'ids', others include them in 'data' or 'uris'.
        try:
            if 'ids' in results:
                ids = results.get('ids', [[]])[0]
            elif 'data' in results:
                data_block = results.get('data', [[]])[0]
                # data_block may be a list of dicts with 'id' keys
                if isinstance(data_block, list):
                    ids = [item.get('id') or item.get('ids') or item.get('uri') for item in data_block]
            elif 'uris' in results:
                ids = results.get('uris', [[]])[0]
            else:
                # fallback: no ids available
                ids = []
        except Exception:
            ids = []

        if not documents:
            print(f"No documents retrieved from Chroma for plan_{plan_id}")
            return jsonify({"error": "No context available for this plan."}), 404

        # Build combined context from the retrieved documents. Keep chunks short-separated.
        retrieved_chunks = documents
        combined_context = "\n---\n".join(retrieved_chunks)

        # Build the strict system/user prompt requested by the user.
        final_system_prompt = (
            "You are a study assistant. Use ONLY the context below taken from the user's saved study plan.\n"
            "If the answer is NOT present in context, say: 'This topic is not in your study material'.\n"
            "Do not hallucinate. Keep answers short and focused."
        )

        final_user_prompt = f"Context:\n{combined_context}\n\nQuestion:\n{user_query}"

        # Call Groq Chat Completion to generate the final answer based ONLY on the retrieved context.
        try:
            response_text, used_model = groq_chat_with_fallback(
                messages=[
                    {"role": "system", "content": final_system_prompt},
                    {"role": "user", "content": final_user_prompt}
                ],
                temperature=0.0,
            )
        except Exception as e:
            print(f"Error during LLM completion in chat-rag: {e}")
            return jsonify({"error": f"LLM error: {e}"}), 500

        # Return answer and the ids of the chunks used as sources
        return jsonify({"answer": response_text, "sources": ids})

    except Exception as e:
        # This will catch errors like the collection not existing.
        print(f"Error during RAG chat: {e}")
        return jsonify({"error": f"An error occurred: {e}"}), 500


# --- Administrative endpoints for inspecting Chroma (safe for local development) ---
@app.route('/chroma/collections', methods=['GET'])
def chroma_list_collections():
    if not chroma_client:
        return jsonify({"error": "ChromaDB not initialized."}), 500
    try:
        cols = chroma_client.list_collections()
        return jsonify({"collections": cols})
    except Exception as e:
        return jsonify({"error": str(e)}), 500


@app.route('/chroma/dump/<collection_name>', methods=['GET'])
def chroma_dump_collection(collection_name):
    if not chroma_client:
        return jsonify({"error": "ChromaDB not initialized."}), 500
    try:
        coll = chroma_client.get_collection(name=collection_name)
        data = coll.get(include=['ids', 'documents', 'metadatas'])
        return jsonify(data)
    except Exception as e:
        return jsonify({"error": str(e)}), 500


# --- 3. RUN THE SERVER ---

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
