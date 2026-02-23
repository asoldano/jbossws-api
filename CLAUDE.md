# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build and Development

**Build Command:** `mvn clean install`

The project uses Maven as its build system. The main build command is:
- `mvn clean install` - Builds the JAR, runs tests, and installs to local Maven repo
- `mvn clean package` - Builds the JAR without installing
- `mvn javadoc:javadoc` - Generates API documentation

**Java Version:** Requires JDK 8+ with a dedicated profile for JDK 23+ (`jdk23`) that enables annotation processing via `-proc:full`.

## Project Structure

This is the **jbossws-api** module, which provides common APIs used across jbossws sub-projects (particularly jbossws-cxf).

### Package Organization

| Package | Purpose |
|---------|---------|
| `org.jboss.ws.api.annotation` | Custom annotations for web services (`@WebContext`, `@EndpointConfig`, `@PolicySets`, `AuthMethod`, `TransportGuarantee`) |
| `org.jboss.ws.api.addressing` | WS-Addressing abstraction layer with `MAP` interface and related classes |
| `org.jboss.ws.api.binding` | Binding customization abstractions (`BindingCustomization`) |
| `org.jboss.ws.api.configuration` | Client configuration utilities (`ClientConfigurer`, `ClientConfigUtil`) |
| `org.jboss.ws.api.handler` | Generic handler abstractions (`GenericHandler`, `GenericLogicalHandler`, `GenericSOAPHandler`) |
| `org.jboss.ws.api.tools` | Contract consumer/provider APIs for WSDL generation and consumption |
| `org.jboss.ws.api.util` | Utility classes for DOM manipulation, security actions, and service loading |
| `org.jboss.ws.api.monitoring` | Monitoring abstractions (`Record`, `RecordFilter`, `RecordProcessor`) |

### Key Abstraction Layers

1. **WS-Addressing MAP Interface**: Provides a stack-independent abstraction over JSR-261 addressing properties for both Native and CXF implementations.

2. **Contract Provider/Consumer API**: Allows tooling integration via SPI for generating WSDL, JAXB wrapper types, and SEI artifacts from endpoint classes (provider), or consuming WSDL to generate client/server code (consumer).

3. **Client Configuration**: Extensible `ClientConfigurer` SPI allows different implementation strategies for setting handlers and properties on JAX-WS `BindingProvider`s.

## Code Style

- Follows the standard JBoss code style
- Uses Apache License 2.0 headers on all source files
- References `eclipse/jboss-style.xml` and `eclipse/jboss-format.xml` for Eclipse formatting (per CONTRIBUTING.md)

<!-- BACKLOG.MD MCP GUIDELINES START -->

<CRITICAL_INSTRUCTION>

## BACKLOG WORKFLOW INSTRUCTIONS

This project uses Backlog.md MCP for all task and project management activities.

**CRITICAL GUIDANCE**

- If your client supports MCP resources, read `backlog://workflow/overview` to understand when and how to use Backlog for this project.
- If your client only supports tools or the above request fails, call `backlog.get_workflow_overview()` tool to load the tool-oriented overview (it lists the matching guide tools).

- **First time working here?** Read the overview resource IMMEDIATELY to learn the workflow
- **Already familiar?** You should have the overview cached ("## Backlog.md Overview (MCP)")
- **When to read it**: BEFORE creating tasks, or when you're unsure whether to track work

These guides cover:
- Decision framework for when to create tasks
- Search-first workflow to avoid duplicates
- Links to detailed guides for task creation, execution, and finalization
- MCP tools reference

You MUST read the overview resource to understand the complete workflow. The information is NOT summarized here.

</CRITICAL_INSTRUCTION>

<!-- BACKLOG.MD MCP GUIDELINES END -->
