package com.enterprisehub.ai.service;

public interface KnowledgeRetriever {

    KnowledgeRetrievalResult retrieve(String question);
}
