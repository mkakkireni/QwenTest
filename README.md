# QwenTest --- Local AI Development with Java & Ollama

A Java 17 application that connects to locally running Ollama models.
The project has evolved from a basic command-line chat client into a
hybrid chat and Retrieval-Augmented Generation (RAG) application with
persistent conversation history and document embeddings.

## Current capabilities

-   **Local LLM integration:** communicates with Ollama through its HTTP
    API.
-   **Multi-turn conversations:** sends conversation history to Ollama's
    `/api/chat` endpoint.
-   **Persistent chat history:** stores conversations and messages in
    MySQL.
-   **Hybrid routing:** routes general questions to direct chat and SAP
    Commerce questions to the RAG flow.
-   **PDF ingestion:** extracts PDF text using Apache PDFBox and splits
    it into page-aware chunks.
-   **Embeddings:** generates document and query embeddings through
    Ollama's `nomic-embed-text` model.
-   **Vector search:** stores 768-dimensional embeddings in PostgreSQL
    with pgvector and retrieves similar chunks using cosine distance.
-   **Grounded responses:** supplies retrieved document chunks to the
    chat model and uses a controlled fallback when no chunks meet the
    configured relevance threshold.
-   **Persistent RAG topic:** retains an initial RAG topic in MySQL to
    help interpret supported follow-up questions.
-   **Performance diagnostics:** reports request duration, prompt and
    generated token counts, and generation speed.

## Architecture

``` text
                         Command-line Java application
                                      |
                         +------------+------------+
                         |                         |
                    QuestionRouter              Main
                         |                         |
               +---------+---------+               |
               |                   |               |
          Direct Chat             RAG              |
               |                   |               |
               |          +--------+---------+      |
               |          |                  |      |
               |     Embedding service   Persistent RAG topic
               |          |                  |
               |       Ollama             MySQL
               |          |
               |    PostgreSQL + pgvector
               |          |
               |    Retrieved PDF chunks
               |          |
               +----------+------------------+
                          |
                    Ollama chat model
```

### Main components

  -----------------------------------------------------------------------
  Component                           Responsibility
  ----------------------------------- -----------------------------------
  `Main`                              Command-line application,
                                      conversation lifecycle, hybrid
                                      chat/RAG orchestration

  `OllamaChatService`                 Calls Ollama chat API and reports
                                      performance metrics

  `OllamaEmbeddingService`            Generates document and query
                                      embeddings

  `QuestionRouter`                    Determines whether a question
                                      should use SAP Commerce RAG

  `RagService`                        Builds the retrieval query,
                                      searches document chunks, applies
                                      the relevance threshold, and
                                      manages the saved RAG topic

  `PdfTextExtractor`                  Extracts text from PDF files page
                                      by page

  `TextChunker`                       Splits page text into overlapping
                                      chunks

  `PdfIngestionService`               Coordinates PDF extraction,
                                      embedding generation, and vector
                                      storage

  `DocumentEmbeddingRepository`       Persists and searches embeddings in
                                      PostgreSQL/pgvector

  `SearchResult`                      Represents a retrieved document
                                      chunk and its similarity distance

  `ConversationRepository`            Persists conversations, messages,
                                      and RAG context in MySQL
  -----------------------------------------------------------------------

## Technology stack

  Technology                 Use
  -------------------------- ---------------------------------------
  Java 17 (SAPMachine)       Application runtime
  Maven 3.9.x                Build
  Ollama                     Local model runtime and HTTP API
  Qwen 3.5 9B                Chat model used during development
  `nomic-embed-text`         Embedding model
  MySQL 8.4                  Conversation and message persistence
  PostgreSQL 17 + pgvector   Vector storage and similarity search
  Apache PDFBox 3            PDF text extraction
  Jackson                    JSON serialization and parsing
  MySQL Connector/J          MySQL JDBC driver
  PostgreSQL JDBC            PostgreSQL JDBC driver
  dotenv-java                Loads local environment configuration

## Prerequisites

Install and configure the following before running the application:

1.  Java 17.
2.  Maven 3.9 or later.
3.  [Ollama](https://ollama.com/) running locally.
4.  MySQL 8.4.
5.  PostgreSQL 17 with the pgvector extension.
6.  Git.

The development environment used a Mac with Apple Silicon. Other
operating systems may require different installation commands and paths.

## Ollama setup

Start Ollama and download the models:

``` bash
ollama pull qwen3.5:9b
ollama pull nomic-embed-text
```

Verify that the models are available:

``` bash
ollama list
```

The application expects the Ollama API at:

``` text
http://localhost:11434
```

The chat model name is selected by the application. The embedding
service uses `nomic-embed-text`.

> Model names and local hardware requirements can vary. Make sure the
> model names configured in the source code match the models installed
> in your Ollama environment.

## Database setup

The application uses two databases for separate responsibilities:

-   **MySQL (`qwentest`):** conversations, messages, and persistent RAG
    topic context.
-   **PostgreSQL (`qwenvectors`):** document chunks and vector
    embeddings.

### MySQL

Create a MySQL database and application user. The development
environment used MySQL 8.4 and the database name `qwentest`.

The MySQL schema includes:

-   `conversations` --- conversation ID, title, timestamps, model, and
    RAG context.
-   `messages` --- conversation ID, role, message content, and creation
    timestamp. Messages reference conversations with a cascading foreign
    key.

Configure the database connection in the project-root `.env` file as
described below.

### PostgreSQL and pgvector

Use a PostgreSQL image that includes pgvector, such as
`pgvector/pgvector:pg17`.

Create the database and user, then enable the vector extension in the
target database:

``` sql
CREATE EXTENSION IF NOT EXISTS vector;
```

The vector repository expects a `document_chunks` table with a
768-dimensional vector column. The development schema is:

``` sql
CREATE TABLE document_chunks (
    id BIGSERIAL PRIMARY KEY,
    document_name TEXT NOT NULL,
    chunk_text TEXT NOT NULL,
    embedding VECTOR(768),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    page_number INTEGER,
    chunk_number INTEGER
);
```

If the table already exists without the page and chunk columns, add
them:

``` sql
ALTER TABLE document_chunks
    ADD COLUMN page_number INTEGER,
    ADD COLUMN chunk_number INTEGER;
```

The embedding dimension must match the embedding model and the
`VECTOR(768)` column.

## Environment configuration

Create a `.env` file in the project root. Do not commit this file.

Example structure (replace the placeholders with your own local
credentials):

``` properties
DB_URL=jdbc:mysql://localhost:3306/qwentest
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password

POSTGRES_URL=jdbc:postgresql://localhost:5432/qwenvectors
POSTGRES_USERNAME=your_postgres_username
POSTGRES_PASSWORD=your_postgres_password
```

**Important:** Check the actual environment-variable names read by
`DocumentEmbeddingRepository` and the other database classes in your
checkout. If they differ from the illustrative PostgreSQL names above,
use the names expected by the source code.

Ensure `.env` is included in `.gitignore`. Never put real database
passwords, API keys, or access tokens in source code or this README.

## Build

From the project root:

``` bash
mvn clean package
```

To check the Maven and Java versions:

``` bash
mvn -version
```

## Run the application

Run the `Main` class from IntelliJ IDEA, or use Maven if the project
`pom.xml` defines an appropriate execution plugin.

The command-line application provides options to:

1.  Start a new conversation.
2.  Resume an existing conversation.

It also supports `exit` to leave the chat loop.

The application uses the selected Ollama model and persists conversation
messages in MySQL.

## Ingest a PDF

The project includes `PdfIngestionService` and `PdfIngestionServiceTest`
for the PDF ingestion workflow.

The ingestion pipeline is:

1.  Read the PDF using PDFBox.
2.  Extract text page by page.
3.  Split each page into overlapping text chunks.
4.  Generate an embedding for each chunk using `nomic-embed-text`.
5.  Store the chunk text, document name, page number, chunk number, and
    embedding in PostgreSQL/pgvector.

The current chunker uses:

-   Chunk size: 2,000 characters.
-   Overlap: 200 characters.

Review the test runner and provide a valid local PDF path before running
ingestion. The development test document was named
`SAP_Commerce_2205_Technical_Design_Document.pdf`; it is not required to
be committed to the repository.

## RAG retrieval behavior

For a RAG question, the application:

1.  Routes the question through `QuestionRouter`.
2.  Builds a retrieval query. A recognized follow-up may include the
    saved RAG topic; a new topic uses the current question alone.
3.  Generates a query embedding with the `search_query:` prefix.
4.  Searches the configured document chunks in PostgreSQL using cosine
    distance.
5.  Accepts chunks at or below the configured maximum cosine distance.
6.  Supplies accepted chunks to the chat model as grounding context.
7.  Returns a controlled fallback when no chunks pass the threshold.

The current `RagService` development settings include:

``` text
Maximum cosine distance: 0.32
Maximum retrieved results: 5
```

These are experimental settings calibrated against the development PDF.
They are not universal relevance thresholds. Evaluate and tune them
using a broader collection of documents and representative questions
before relying on them in production.

The current follow-up detection uses phrase-based indicators. It is a
simple first implementation and may misclassify some new questions or
follow-ups. More robust topic classification and multi-document
retrieval are future improvements.

## Development notes

-   Keep the chat model and embedding model responsibilities separate.
-   Document embeddings use the `search_document:` prefix and query
    embeddings use the `search_query:` prefix.
-   The embedding model currently produces 768-dimensional vectors.
-   The application currently demonstrates RAG against a specific SAP
    Commerce design document; general multi-document management is not
    yet implemented.
-   The controlled fallback is intended to avoid answering from general
    model knowledge when relevant document context is unavailable.
-   Model output limits and performance diagnostics are configured in
    the chat service and calling code.

## Project structure

``` text
QwenTest/
├── pom.xml
├── .gitignore
├── .env                       # Local only; do not commit
└── src/
    └── main/
        └── java/
            └── org/
                └── murali/
                    └── ai/
                        ├── Main.java
                        ├── ConversationRepository.java
                        ├── OllamaChatService.java
                        ├── OllamaEmbeddingService.java
                        ├── QuestionRouter.java
                        ├── RagService.java
                        ├── PdfTextExtractor.java
                        ├── TextChunk.java
                        ├── TextChunker.java
                        ├── PdfIngestionService.java
                        ├── DocumentEmbeddingRepository.java
                        └── SearchResult.java
```

Additional test and diagnostic classes are located in the same Java
package.

## Version history

  Version   Milestone
  --------- --------------------------------------------------------------
  V1        Java integration with Ollama
  V2        Multi-turn chat using Ollama `/api/chat`
  V3        Senior Java Architect system prompt
  V4        Persistent conversations and message history using MySQL
  V5        PDF-based RAG with Ollama embeddings and PostgreSQL/pgvector

### Version 5 Git commit

``` text
50f48c7 Implement Java-based RAG with PostgreSQL and Ollama
```

## Repository

<https://github.com/mkakkireni/QwenTest>

## Roadmap

Potential next steps:

-   Support multiple documents and document-level management.
-   Improve topic switching and follow-up classification.
-   Add stronger retrieval evaluation and relevance filtering.
-   Return structured source citations (document name, page, and chunk).
-   Add document deletion and re-ingestion workflows.
-   Explore Spring AI after the core Java implementation is established.
-   Add automated integration tests for database, Ollama, ingestion, and
    retrieval workflows.

## Security

-   Keep `.env` out of Git.
-   Use local development credentials that are not reused elsewhere.
-   Do not commit private PDFs or customer-sensitive documents.
-   Restrict database ports and credentials appropriately outside a
    local development environment.
-   Review prompts and retrieved document content as untrusted input.
