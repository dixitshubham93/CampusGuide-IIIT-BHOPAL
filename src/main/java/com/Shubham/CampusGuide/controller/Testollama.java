package com.Shubham.CampusGuide.controller;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(path="/api/v1/test")
public class Testollama {
    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public Testollama(ChatClient.Builder chatClientBuilder, @Qualifier("faculty-collection") VectorStore vectorStore){
        this.vectorStore = vectorStore;
        this.chatClient = chatClientBuilder.build();
    }
    @GetMapping
    String generation(@RequestParam String userInput){
        return this.chatClient.prompt()
                .user(userInput)
                .call()
                .content();
    }

    @GetMapping("/store")
    public String storeDocument() {

        Document document = new Document(
                "IIIT Bhopal offers B.Tech in Computer Science and Engineering."
        );

        vectorStore.add(List.of(document));

        return "Document stored successfully in Qdrant!";
    }
}
