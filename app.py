import os
from dotenv import load_dotenv
from flask import Flask, request, jsonify
from langchain_openai import ChatOpenAI
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.output_parsers import StrOutputParser

# --- 1. INITIALIZATION ---

# Load environment variables from .env file
load_dotenv()

# Set up environment variables for LangChain and OpenAI
# (Best practice is to do this before importing/using the libraries)
os.environ['OPENAI_API_KEY'] = os.getenv("OPENAI_API_KEY")
os.environ["LANGCHAIN_API_KEY"] = os.getenv("LANGCHAIN_API_KEY")
os.environ["LANGCHAIN_TRACING_V2"] = "true"
os.environ["LANGCHAIN_PROJECT"] = os.getenv("LANGCHAIN_PROJECT")

# Initialize the Flask app
app = Flask(__name__)

# --- 2. LANGCHAIN SETUP ---

# Initialize the LLM model
try:
    llm = ChatOpenAI(model="gpt-4o")
except Exception as e:
    print(f"Error initializing ChatOpenAI: {e}")
    llm = None

# Create the prompt template
prompt = ChatPromptTemplate.from_messages(
    [
        ("system", "You are an expert AI assistant. Your task is to generate a detailed, day-by-day study plan based on the user's request. Return the plan in a clear, well-structured format."),
        ("user", "{input}")
    ]
)

# Create the output parser
output_parser = StrOutputParser()

# Create the full chain
if llm:
    chain = prompt | llm | output_parser
else:
    chain = None

# --- 3. CREATE API ENDPOINT ---

@app.route('/generate-study-plan', methods=['POST'])
def generate_study_plan():
    """
    This endpoint receives a prompt from the Android app,
    generates a study plan using LangChain, and returns it.
    """
    if not chain:
        return jsonify({"error": "LLM chain not initialized. Check API keys and server logs."}), 500

    # Get the JSON data from the request body
    data = request.get_json()

    # Check if the 'prompt' key exists in the JSON data
    if not data or 'prompt' not in data:
        return jsonify({"error": "Missing 'prompt' in request body"}), 400

    user_prompt = data['prompt']

    try:
        # Invoke the LangChain to get the response
        response = chain.invoke({"input": user_prompt})
        
        # Return the response as JSON
        return jsonify({"study_plan": response})

    except Exception as e:
        # Handle any errors during the API call
        print(f"Error invoking LangChain: {e}")
        return jsonify({"error": f"An error occurred while generating the plan: {e}"}), 500

# --- 4. RUN THE SERVER ---

if __name__ == '__main__':
    # Use 0.0.0.0 to make the server accessible from your local network
    # This is necessary for the Android emulator to connect to it.
    app.run(host='0.0.0.0', port=5000, debug=True)