-- =============================================================================
-- pgvector 首次初始化脚本
-- 开启向量扩展，并给出 D7/D8 知识库检索用的最小表结构（1536 维 = text-embedding-3-small）
-- =============================================================================
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS rag_chunk (
  id           BIGSERIAL PRIMARY KEY,
  doc_id       VARCHAR(64)  NOT NULL,
  chunk_no     INT          NOT NULL,
  content      TEXT         NOT NULL,
  embedding    vector(1536) NOT NULL,
  tenant_id    VARCHAR(64)  NOT NULL DEFAULT 'public',
  created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- HNSW 近似最近邻索引：数据量小时暴力扫描即可，量大时再靠它兜性能
CREATE INDEX IF NOT EXISTS idx_rag_chunk_embedding
  ON rag_chunk USING hnsw (embedding vector_cosine_ops);
