# SOTRES Simulator

SOTRES Simulator is a Spring Boot application designed to act as a bridge and simulator for ISO8583 messages.
It can operate as both a server (receiving connections from a `DESTINATION` client) and a channel (connecting to a `SOURCE` server).

```plantuml
@startuml
[SOURCE server] - [sotres-simulator]: sotres-simulator as a client 
[sotres-simulator] - [DESTINATION client]:  sotres-simulator as a server
@enduml
```

## Features

- **ISO8583 Bridge**: Routes messages between `SOURCE` and `DESTINATION`.
- **Message Simulator**: Intercepts messages and returns predefined responses based on matchers.
- **Dynamic Matcher Configuration**: Configure simulation behavior (delays, field overrides, no-response) via REST API at runtime.
- **Bi-directional Support**: Handles requests initiated from both `SOURCE` and `DESTINATION`.

## Prerequisites

- Java 21
- Maven

## Configuration

The application can be configured using environment variables:

| Environment Variable | Description | Default |
| --- | --- | --- |
| `SOURCE_HOST` | Hostname of the SOURCE server | |
| `SOURCE_PORT` | Port of the SOURCE server | |
| `DESTINATION_PORT` | Local port to listen for DESTINATION connections | |
| `TIMEOUT` | Connection/Response timeout in milliseconds | |

## How to Run

1. Build the project:
   ```bash
   ./mvnw clean package
   ```

2. Run the application:
   ```bash
   export SOURCE_HOST=localhost
   export SOURCE_PORT=8000
   export DESTINATION_PORT=9000
   export TIMEOUT=30000
   java -jar target/sotres-simulator-0.0.1-SNAPSHOT.jar
   ```

## Matcher API

You can configure how the simulator responds to specific messages using the Matcher API.

### Create/Update Matcher
`POST /api/matcher`

**Request Body:**
```json
{
  "source": "DESTINATION",
  "mti": "0200",
  "context": {
    "noResponse": false,
    "delayInMillis": 1000,
    "matcherOverwrite": {
      "39": "00"
    }
  }
}
```
- `source`: Either `SOURCE` or `DESTINATION`.
- `mti`: Message Type Indicator to match.
- `context`:
    - `noResponse`: If `true`, the simulator will not send any response.
    - `delayInMillis`: Artificial delay before responding.
    - `matcherOverwrite`: Map of field numbers and values to overwrite in the response message.

### Get All Matchers
`GET /api/matcher`

## Message Flows

### Destination Initiated
When you initiate an ISO8583 message from `DESTINATION`, it works as follows:

```puml
@startuml

autonumber
title "DESTINATION" initiated

DESTINATION -> DestinationRequestListener: send request message
DestinationRequestListener -> DestinationRequestListener: check message match matcher

alt match
  DestinationRequestListener --> DESTINATION: send simulator response directly
else
  DestinationRequestListener -> IsoBridgeRouter: send message
  alt message is request
    IsoBridgeRouter -> IsoBridgeRouter: put into "destinationToSource" queue
    IsoBridgeRouter -> SourceChannel: send request message
    SourceChannel --> IsoBridgeRouter: receive response message
    IsoBridgeRouter -> IsoBridgeRouter: remove from "destinationToSource" queue
    IsoBridgeRouter --> DESTINATION: send response message
  end
end

@enduml 
```

### Source Initiated
When you initiate an ISO8583 message from `SOURCE`, it works as follows:

```puml
@startuml

autonumber
title "SOURCE" initiated

SOURCE -> IsoBridgeRouter: send request message
alt message is request
  IsoBridgeRouter -> IsoBridgeRouter: check message match matcher
  alt match
    IsoBridgeRouter --> SOURCE: send simulator response directly
  else
    IsoBridgeRouter -> IsoBridgeRouter: put to "sourceToDestination" queue
    IsoBridgeRouter -> DestinationSource: send request message
    DestinationSource --> DestinationRequestListener: receive response message
    DestinationRequestListener -> IsoBridgeRouter: send response from destination
    alt message is not request
    IsoBridgeRouter -> IsoBridgeRouter: remove "sourceToDestination"" queue
    IsoBridgeRouter --> SOURCE: send response
    end
  end   
end

@enduml
```
```