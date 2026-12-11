#!/usr/bin/env bash
# Starts the Library Management System (Java 8 or newer).
cd "$(dirname "$0")"
exec java -cp "build/classes:lib/*" lms.App
