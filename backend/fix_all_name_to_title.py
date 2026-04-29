#!/usr/bin/env python3
"""
Script para corrigir name -> title em TODOS os arquivos Java
"""
import os
import re
import glob

def fix_file(file_path):
    """Corrige name -> title em um arquivo Java"""
    try:
        with open(file_path, 'r', encoding='utf-8') as f:
            content = f.read()
        
        original = content
        
        # 1. Campo "private String name;" -> "private String title;"
        content = re.sub(r'private\s+String\s+name\s*;', 'private String title;', content)
        
        # 2. Campo com anotações @JsonProperty("title") + name
        content = re.sub(r'@JsonProperty\("title"\)\s*\n\s*private String name;', 
                        'private String title;', content)
        
        # 3. Getters: getName() -> getTitle()
        content = re.sub(
            r'(public\s+String\s+getName\(\)\s*\{\s*return\s+)name(\s*;\s*\})',
            r'\1title\2',
            content
        )
        
        # 4. Setters: setName( -> setTitle(
        content = re.sub(
            r'(public\s+void\s+setName\()([^)]+)(\)\s*\{\s*this\.)name',
            r'\1\2\3title',
            content
        )
        
        # 5. Builder: .name( -> .title(
        content = re.sub(
            r'(\w+)\.builder\(\)\.name\(', 
            r'\1.builder().title(', 
            content
        )
        content = re.sub(
            r'\.name\(([^)]+)\)', 
            r'.title(\1)', 
            content
        )
        
        # 6. request.getName() -> request.getTitle()
        content = re.sub(r'(\w+)\.getName\(\)', r'\1.getTitle()', content)
        
        # 7. variant.getName() -> variant.getTitle()
        content = re.sub(r'(\w+)\.getName\(\)', r'\1.getTitle()', content)
        
        # 8. Remover "return getName();" em getTitle() - redundante
        content = re.sub(
            r'public\s+String\s+getTitle\(\)\s*\{\s*return\s+getName\(\)\s*;\s*\}',
            '',
            content
        )
        
        if content != original:
            with open(file_path, 'w', encoding='utf-8') as f:
                f.write(content)
            return True
        return False
    except Exception as e:
        print(f"  ERRO {file_path}: {e}")
        return False

def main():
    base = "/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java"
    
    # Todos os arquivos Java
    java_files = glob.glob(f"{base}/**/*.java", recursive=True)
    
    print(f"Processando {len(java_files)} arquivos...")
    
    fixed = 0
    for file_path in java_files:
        rel_path = file_path.replace(base + "/", "")
        if fix_file(file_path):
            print(f"  OK: {rel_path}")
            fixed += 1
    
    print(f"\n=== {fixed} arquivos corrigidos ===")

if __name__ == "__main__":
    main()