#!/usr/bin/env bash
# Reorder Java import statements according to groups: java, javax, org, com
# Usage: ./reorder_imports.sh [optional path]
# If no path is given, defaults to the project's src directory.

set -euo pipefail

ROOT_DIR="${1:-backend/src/main/java}"

# Find all .java files
find "$ROOT_DIR" -name "*.java" | while read -r file; do
  # Read file content
  content=$(<"$file")
  # Split into three parts: before imports (including package), imports block, after imports
  # Use awk to locate the import block
  before=$(awk 'BEGIN{found=0} {if($0 ~ /^import /) {found=1; exit} print}' "$file")
  imports=$(awk 'found{print} $0 ~ /^import /{found=1}' "$file" | grep '^import ' || true)
  after=$(awk 'found{if($0 !~ /^import /) print}' "$file" | tail -n +$(awk 'BEGIN{c=0} {if($0 ~ /^import /) c++; else if(c>0) {print NR; exit}}' "$file"))
  if [ -z "$imports" ]; then
    continue
  fi
  # Sort imports into groups preserving alphabetical order within each group
  java_imports=$(echo "$imports" | grep '^import java\.' | sort)
  javax_imports=$(echo "$imports" | grep '^import javax\.' | sort)
  org_imports=$(echo "$imports" | grep '^import org\.' | sort)
  com_imports=$(echo "$imports" | grep '^import com\.' | sort)
  other_imports=$(echo "$imports" | grep -v '^import java\.' | grep -v '^import javax\.' | grep -v '^import org\.' | grep -v '^import com\.' | sort)
  # Assemble new imports block with single blank line between groups if they exist
  new_imports=""
  for group in "$java_imports" "$javax_imports" "$org_imports" "$com_imports" "$other_imports"; do
    if [ -n "$group" ]; then
      if [ -n "$new_imports" ]; then
        new_imports+=$'\n'
      fi
      new_imports+="$group"
    fi
  done
  # Write back to file
  printf "%s\n\n%s\n%s" "$before" "$new_imports" "$after" > "$file"
done

echo "Import reordering completed."
