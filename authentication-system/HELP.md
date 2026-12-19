# _ARGUS_

## **1. Project Overview**

Argus is a standalone identity provider (IdP) and authentication service. It allows multiple independent applications---such as an e-commerce platform, college management system, and project management platform---to rely on one central service for user identity, authentication, and token issuance.

Instead of each application storing passwords and implementing its own login system, applications delegate sign-in to Argus. Each application continues to own its business data.

![](/fafa.png)

### 1.1 Core objectives

Centralize end-user identity records and credential management.
Provide secure authentication using OAuth 2.0 and OpenID Connect (OIDC).
Support Single Sign-On (SSO) across registered applications.
Issue, validate, refresh, and revoke tokens.
Support application-specific roles and permissions without mixing them with global identity.
Provide account recovery, email verification, session management, and audit trails.
Offer documented integration flows that external applications can implement.

### 1.2 Non-goals

Argus is not: - An e-commerce, college, or project-management backend. - A place to store orders, carts, attendance, course records, or other application business data. - A general-purpose API gateway. - A replacement for each application's business authorization rules. - A system that should invent its own authentication protocol or cryptographic token format.

Use established standards and mature Spring ecosystem components wherever possible.

## 2. Core Domain Concepts

It is important to distinguish the application developer, the registered application, and the end user.

### 2.1 Platform administrator

A trusted operator who manages the Argus deployment. Responsibilities may include reviewing applications, disabling compromised clients, managing platform configuration, and inspecting security events.

### 2.2 Application developer / application owner

A developer or organization that wants an application to use Argus. They create an application registration and configure permitted redirect URIs, scopes, and client authentication methods.

### 2.3 Registered application (OAuth client)

An application registered in Argus, for example:

My E-Commerce
College Management
Project Management

Each registration has a client identifier, allowed redirect URIs, allowed grant types, scopes, and other OAuth client settings. A confidential server-side client may have a client secret or stronger client authentication. A browser-only or native public client must not contain a client secret.

### 2.4 End user

A person who creates an identity and signs in to one or more registered applications. Argus owns their central identity and credentials.

### 2.5 Local application profile

An application-specific record maintained by the relying application. For example, the e-commerce database may store a customer's display name, phone number, shipping addresses, cart, and orders.

The local profile references the central identity using the stable OIDC subject (sub) or an equivalent immutable issuer-plus-subject pair. Do not use email as the permanent identity key because email addresses can change.

## 3. System Boundaries and Data Ownership

### 3.1 Argus owns

Central user ID / subject.
Email address and verification status.
Password hash and credential lifecycle.
Account status (active, locked, disabled, pending verification).
Authentication factors and recovery methods.
Registered OAuth clients.
Authorization grants and consent records, where applicable.
Refresh-token and session records.
Global security and authentication audit events.

### 3.2 Each client application owns
Its local profile and preferences.
Its business-specific roles and permissions.
Orders, carts, payments, addresses, attendance, courses, projects, and other domain records.
Application-specific onboarding state.
Business audit events.

## 4. Main User Journeys

###    4.1 Application registration

   An application owner signs in to the Argus developer/admin console.
   They register an application and provide its name and type.
   They configure exact redirect URIs, allowed scopes, and permitted OAuth flows.
   Argus issues a client ID.
   If the application is a confidential server-side client, Argus provisions a client secret or supports a stronger client-authentication method.
   The owner configures the client in the application backend.
   The application uses the OIDC discovery document and published signing keys to integrate.

### 4.2 End-user registration from a client application

A visitor selects Create account in the e-commerce application.
The e-commerce application redirects the browser to Argus's hosted registration/sign-in experience, identifying the registered client and requested scopes.
The visitor submits registration details to Argus.
Argus validates the input, checks uniqueness and policy, hashes the password using a modern password-hashing function, and creates the central identity.
Argus sends an email-verification challenge if required by policy.
Once the required registration and verification steps are complete, Argus continues the OIDC authorization flow.
The client receives an authorization code at its pre-registered redirect URI.
The client backend exchanges the code securely for tokens.
The e-commerce backend validates the identity result and creates its own local customer profile using the stable issuer and subject.
The user can use e-commerce features.

### 4.3 Returning user login

The user selects Login in a client application.
The client redirects the browser to Argus's authorization endpoint.
If the user already has an active Argus browser session, Argus may continue without asking for credentials again, subject to client policy and requested authentication requirements.
Otherwise, the user enters credentials on the Argus domain.
Argus verifies the credentials and account status.
Argus returns an authorization code to the registered redirect URI.
The client exchanges the code for tokens.
The client validates the ID token and establishes its own application session.
The client uses the access token when calling APIs that accept Argus-issued access tokens.