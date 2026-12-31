# SafeNetix

### AI-Powered Child Online Safety and Monitoring System

**SafeNetix** is an AI-powered child online safety and parental monitoring solution primarily designed to promote safer digital interactions on **Roblox**.

Children increasingly interact with other players through online gaming platforms, where conversations may expose them to cyberbullying, inappropriate language, manipulation, grooming attempts, threats, and other online safety risks.

SafeNetix aims to address these concerns through an integrated system consisting of a Parent Application, a Child Application, and a secure AI-powered backend.

The system is designed to capture and analyse children's online communications, identify potentially harmful interactions, and provide parents with timely alerts and relevant safety information so they can take informed action.

## Project Objectives

- Promote children's safety during online gaming and digital communication.
- Monitor and analyse communication on Roblox, with an initial focus on in-game text interactions.
- Identify potentially harmful communication patterns using AI-based analysis.
- Detect suspicious behaviour, abusive language, threats, grooming indicators, and other potential online risks.
- Provide parents with meaningful alerts and access to safety-related information.
- Maintain secure communication between child devices, backend services, and parent accounts.
- Support responsible parental monitoring through consent and privacy controls.

## Project Components

### 1. Parent Application

The Parent Application provides parents with a centralised interface to manage their children's digital safety.

Key functionalities include:

- Parent registration, authentication, and secure account management.
- Child profile creation and management.
- Secure child-device pairing through a one-time pairing code.
- Monitoring status and consent management.
- Access to AI-generated risk assessments and safety alerts.
- Communication-related safety information and alert history.
- Notification preferences and quiet-hour configuration.
- Privacy settings and parental controls.

### 2. Child Application

The Child Application is designed to operate on the child's Android device and support secure device integration with the SafeNetix backend.

Key functionalities include:

- Secure device pairing using a one-time pairing code generated through the Parent Application.
- Device authentication using securely stored device credentials.
- Verification of the paired child profile.
- Support for the planned communication-monitoring functionality.
- Secure submission of captured communication data to the backend.
- Consent and monitoring-state enforcement.

The objective is to support the monitoring of relevant Roblox communication while respecting platform restrictions, device permissions, and privacy requirements.

### 3. Backend System

The backend acts as the central processing and communication layer connecting both Android applications.

Key responsibilities include:

- RESTful API development using FastAPI.
- Parent authentication and authorisation.
- Child-device authentication and verification.
- Secure device-pairing management.
- Communication data validation and processing.
- AI-powered communication analysis.
- Risk classification and safety assessment.
- Storage of communication records, risk results, and alerts.
- Parent notification management through Firebase Cloud Messaging.
- Notification scheduling, retry handling, and quiet-hour enforcement.

## Technology Stack

| Component               | Technologies                                                            |
| ----------------------- | ----------------------------------------------------------------------- |
| Parent Application      | Kotlin, Jetpack Compose, Android SDK                                    |
| Child Application       | Kotlin, Jetpack Compose, Android SDK                                    |
| Backend                 | Python, FastAPI, Uvicorn, REST API, Firebase Admin SDK, Pydantic        |
| Database                | MySQL, SQLAlchemy, DBeaver                                              |
| AI and Machine Learning | Python, Scikit-learn, NumPy, Logistic Regression, TF-IDF, Google Gemini |
| API Communication       | Retrofit                                                                |
| Notifications           | Firebase Cloud Messaging                                                |
| Database Migrations     | Alembic                                                                 |
| Development Tools       | Android Studio, Visual Studio Code, Git, GitHub                         |

## System Architecture and Workflow

SafeNetix follows an integrated architecture in which the Child Application, Backend System, AI Analysis Engine, Database, and Parent Application work together to identify and communicate potential online safety concerns.

### Step 1: Parent Registration and Child Profile Setup

The process begins with the parent registering and signing in to the SafeNetix Parent Application.

After authentication, the parent can create a child profile by providing the required child information and selecting the supported monitoring platform, initially Roblox.

The parent can manage the child's profile, monitoring preferences, and applicable consent settings through the application.

### Step 2: Secure Device Pairing

To establish a trusted connection between the child's device and the parent's account:

1. The parent generates a unique, one-time pairing code through the Parent Application.
2. The child enters this code into the Child Application.
3. The backend validates the pairing code, its expiry, and its usage status.
4. Once pairing is successful, the backend associates the child device with the corresponding child profile.
5. Device credentials are issued and securely stored on the child's device using Android Keystore-backed storage.

This mechanism establishes an authenticated relationship between the child's device and the SafeNetix backend.

### Step 3: Roblox Communication Monitoring and Data Capture

The primary monitoring objective of SafeNetix is to capture relevant communication exchanged by children while interacting with other players on Roblox.

The intended monitoring workflow focuses initially on in-game text communication, including messages sent and received during gaming interactions.

The system is designed to collect relevant communication information, such as:

- Message content.
- Sender or communication participant information, where available.
- Platform identification.
- Conversation or session identification.
- Relevant communication metadata.

The captured communication is intended to be securely transferred from the Child Application to the SafeNetix backend for further processing.

Monitoring is subject to applicable consent, device permissions, technical feasibility, and platform policies.

### Step 4: Secure Backend Communication and Validation

Once communication data reaches the backend, the system performs security and validation checks before processing it.

These checks include:

- Verification of the device ID and authentication token.
- Confirmation that the device is paired with the requested child profile.
- Validation of the communication request and its required fields.
- Verification of parent-child ownership relationships.
- Enforcement of child consent and monitoring-active status.
- Validation of platform and communication permissions.

Only authorised and valid communication requests proceed to the analysis stage.

### Step 5: AI-Powered Communication Analysis

After validation, the backend forwards the communication content to the AI analysis component.

The purpose of the analysis engine is to understand the context and identify potentially harmful communication patterns rather than relying only on individual keywords.

The analysis is intended to identify indicators associated with:

- Abusive or inappropriate language.
- Cyberbullying and harassment.
- Suspicious communication patterns.
- Threats and intimidation.
- Potential grooming and manipulation attempts.
- Requests for private or intimate information.
- Other potentially harmful online interactions.

The system produces a structured analysis containing a risk category, risk assessment, explanation, and relevant safety indicators.

### Step 6: Risk Classification and Database Storage

Based on the AI analysis, communication is categorised according to its assessed safety level.

The SafeNetix risk classification includes:

- **SAFE:** No significant safety concern identified.
- **MEDIUM:** Communication contains potentially concerning indicators requiring attention.
- **HIGH:** Communication indicates significant potential safety risks.
- **SEVERE:** Communication indicates critical safety concerns requiring urgent parental attention.

Risk assessment information is stored in the MySQL database along with the associated communication record.

This provides a structured record of analysed interactions and supports the generation and management of parental safety alerts.

### Step 7: Alert Generation and Parent Notification

When the analysis identifies a communication requiring parental attention, the backend generates a corresponding safety alert.

The notification workflow then processes eligible alerts according to the parent's notification preferences.

Firebase Cloud Messaging (FCM) is used to deliver push notifications to the Parent Application.

The notification system also supports:

- Notification preference enforcement.
- Quiet-hour restrictions.
- Higher-priority handling for severe safety concerns.
- Notification retry mechanisms.
- Background notification processing.

Only severe alerts bypass the configured quiet hours.

### Step 8: Parent Dashboard and Safety Awareness

The parent receives relevant safety notifications and can open the Parent Application to review the available information.

Through the dashboard, parents can:

- View generated safety alerts.
- Review risk classifications and AI-generated explanations.
- Monitor child profiles and pairing status.
- Review available communication-related safety information.
- Manage notification and privacy preferences.
- Stay informed about potential risks in their child's online interactions.

The objective is to help parents recognise concerning digital interactions and respond appropriately.

---

**SafeNetix — Building a Safer Digital Environment for Children.**
