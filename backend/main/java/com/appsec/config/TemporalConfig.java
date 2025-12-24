package com.appsec.config;

import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Configures Temporal client as CDI bean with namespace and connection settings.
 */
@ApplicationScoped
public class TemporalConfig {

    @ConfigProperty(name = "temporal.namespace", defaultValue = "citi")
    String namespace;

    @ConfigProperty(name = "temporal.address", defaultValue = "localhost:7233")
    String address;

    @Produces
    @ApplicationScoped
    public WorkflowClient workflowClient() {
        // Create service stub
        WorkflowServiceStubsOptions serviceStubsOptions = WorkflowServiceStubsOptions.newBuilder()
            .setTarget(address)
            .build();
        
        WorkflowServiceStubs service = WorkflowServiceStubs.newServiceStubs(serviceStubsOptions);
        
        // Create client options
        WorkflowClientOptions clientOptions = WorkflowClientOptions.newBuilder()
            .setNamespace(namespace)
            .build();
        
        // Create and return client
        return WorkflowClient.newInstance(service, clientOptions);
    }
}

