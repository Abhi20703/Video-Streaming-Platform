# Video Streaming Platform
![CI](https://github.com/Abhi20703/Video-Streaming-Platform/actions/workflows/ci.yml/badge.svg)

A Netflix-style video streaming backend built with Spring Boot microservices. Upload a video once and it is encoded into four qualities, packaged as HLS, stored privately on AWS S3 and streamed through signed URLs.

![StreamBox playing a video](docs/screenshots/streambox-page.gif)

## Features

- Automatic encoding to **1080p, 720p, 480p and 360p** with FFmpeg
- Event-driven processing with Apache Kafka
- Adaptive bitrate playback with HLS.js
- Private S3 bucket with signed URLs that expire after 60 minutes
- Movie catalog with genre filtering and title search

## Architecture

```mermaid
flowchart TD
    A[Client] -->|Add movie| C[Content Service]
    C --> DB[(MySQL)]
    A -->|Upload video| V[Video Service]
    V -->|Raw video| S3[(AWS S3)]
    V -->|video.uploaded| K{{Kafka}}
    K --> E[Encoding Service]
    K --> C
    E -->|HLS segments| S3
    E -->|video.encoded| K
    K --> C
    K --> ST[Streaming Service]
    ST --> R[(Redis)]
    P[HLS Player] -->|Request stream| ST
    ST -->|Signed playlist| P
    S3 -->|Video segments| P
```

| Service | Port | Responsibility |
|---|---|---|
| `content-service` | 8081 | Movie catalog, search and genres |
| `video-service` | 8082 | Raw video upload and `video.uploaded` event |
| `encoding-service` | 8083 | FFmpeg encoding and HLS generation |
| `streaming-service` | 8084 | Signed URLs and HLS playlists |

## Tech Stack

**Backend:** Java 17, Spring Boot 4, Spring Kafka  
**Data:** MySQL, Redis  
**Media:** FFmpeg, HLS, HLS.js  
**Infrastructure:** AWS S3, Apache Kafka, Docker Compose

## Getting Started

### Prerequisites

Java 17 or later, Maven, Docker Desktop, FFmpeg and an AWS account.

```bash
# Windows
winget install ffmpeg
# macOS
brew install ffmpeg
```

### 1. Set up AWS S3

1. Create a bucket and keep **Block all public access** enabled.
2. Create an IAM user with read and write access to that bucket, then generate an access key.
3. Under **Permissions → CORS**, add:

```json
[
  {
    "AllowedHeaders": ["*"],
    "AllowedMethods": ["GET", "HEAD"],
    "AllowedOrigins": ["*"],
    "ExposeHeaders": []
  }
]
```

> `*` is meant for local testing. Restrict it to your own domain in production.

### 2. Set environment variables

| Variable | Description |
|---|---|
| `AWS_ACCESS_KEY` | IAM access key |
| `AWS_SECRET_KEY` | IAM secret key |
| `AWS_REGION` | Bucket region, e.g. `ap-south-1` |
| `AWS_BUCKET_NAME` | Bucket name |
| `DB_PASSWORD` | MySQL password |

### 3. Start the infrastructure

```bash
docker-compose up -d
```

Give Kafka about 30 seconds to start.

### 4. Run the services

Run each command in a separate terminal from the project root:

```bash
cd content-service && mvn spring-boot:run
cd video-service && mvn spring-boot:run
cd encoding-service && mvn spring-boot:run
cd streaming-service && mvn spring-boot:run
```

## Walkthrough

### 1. Add a movie

`POST http://localhost:8081/api/v1/movies`

```json
{
  "title": "Test Movie",
  "description": "A mind bending movie",
  "genre": "SCI_FI",
  "director": "Abhi",
  "cast": "Abhishek",
  "releaseYear": 2026,
  "rating": 8.8,
  "durationMinutes": 148
}
```

![Creating a movie in Postman](docs/screenshots/create-movie.png)

### 2. Upload a video

`POST http://localhost:8082/api/v1/videos/upload/{movieId}` as `multipart/form-data` with the key `file`.

![Uploading a video in Postman](docs/screenshots/upload-video.png)

### 3. Automatic encoding

Key lines from the `encoding-service` log:

```text
15:03:45  Encoded 1080p successfully
15:03:54  Encoded 720p successfully
15:03:58  Encoded 480p successfully
15:04:00  Encoded 360p successfully
15:04:00  Master playlist generated
15:04:05  All encoded files uploaded to S3
```

![Encoded output in the S3 bucket](docs/screenshots/s3-output.png)

### 4. Check the movie status

`GET http://localhost:8081/api/v1/movies/{movieId}` returns `videoStatus: READY`.

![Movie marked as ready](docs/screenshots/movie-ready.png)

### 5. Get the streaming URL

`GET http://localhost:8084/api/v1/stream/{movieId}`

![Signed streaming URL response](docs/screenshots/streaming-url.png)

### 6. Play the video

Open `video-streaming.html` in Chrome, enter the movie ID and click **Play**.

## API Reference

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `:8081/api/v1/movies` | Add a movie |
| `GET` | `:8081/api/v1/movies` | List all movies |
| `GET` | `:8081/api/v1/movies/{id}` | Get a movie |
| `GET` | `:8081/api/v1/movies/genre/{genre}` | Filter by genre |
| `GET` | `:8081/api/v1/movies/search` | Search by title |
| `POST` | `:8082/api/v1/videos/upload/{movieId}` | Upload a video |
| `GET` | `:8084/api/v1/stream/{movieId}` | Get the streaming URL |
| `GET` | `:8084/api/v1/stream/{movieId}/playlist` | Get the signed playlist |

## Kafka Topics

| Topic | Publisher | Consumers |
|---|---|---|
| `video.uploaded` | Video Service | Encoding, Content |
| `video.encoded` | Encoding Service | Streaming, Content |

## Troubleshooting

| Problem | Fix |
|---|---|
| `org.springframework.kafka...` does not exist | Add `spring-boot-starter-kafka` to the service's `pom.xml` |
| `NoClassDefFoundError: com/fasterxml/jackson...` | Use `JacksonJsonSerializer` and `JacksonJsonDeserializer` (Spring Boot 4) |
| `Could not resolve placeholder 'aws.access-key'` | Add the `aws` block to `application.yaml` and set the environment variables |
| Player loads but shows no video | Check the bucket's CORS rule and the browser console |

## Project Structure

```text
├── content-service/
├── video-service/
├── encoding-service/
├── streaming-service/
├── docs/screenshots/
├── video-streaming.html
├── docker-compose.yml
└── README.md
```

## Author

**Abhishek Swami** · [LinkedIn](https://www.linkedin.com/in/abhishek-swami-573910357) · abhishek.swami027@gmail.com
