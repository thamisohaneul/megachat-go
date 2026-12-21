
import os

def check_braces(file_path):
    stack = []
    with open(file_path, 'r') as f:
        for i, line in enumerate(f):
            for char in line:
                if char == '{':
                    stack.append(('{', i + 1))
                elif char == '}':
                    if not stack:
                        print(f"Extra '}}' at line {i + 1}")
                        return
                    stack.pop()
    if stack:
        char, line = stack[-1]
        print(f"Missing '}}' for '{{' at line {line}")

# Use the absolute path from the root of the project, which seems to be /
check_braces('app/src/main/java/com/example/ui/screens/PeepsProfileAndAuthScreen.kt')
