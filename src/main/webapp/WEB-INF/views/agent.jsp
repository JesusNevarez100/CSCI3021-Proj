<!DOCTYPE html>
<html>
<head>
    <title>Agentic AI - Torrent Search</title>
    <style>
        body {
            font-family: Arial, sans-serif;
            max-width: 800px;
            margin: 0 auto;
            padding: 20px;
        }
        .request-form {
            margin: 20px 0;
            padding: 15px;
            border: 1px solid #ccc;
            border-radius: 5px;
            background: #f9f9f9;
        }
        .request-form input[type="text"] {
            width: 70%;
            padding: 10px;
            font-size: 16px;
            border: 1px solid #ccc;
            border-radius: 3px;
        }
        .request-form button {
            padding: 10px 20px;
            font-size: 16px;
            background: #007bff;
            color: white;
            border: none;
            border-radius: 3px;
            cursor: pointer;
        }
        .request-form button:hover {
            background: #0056b3;
        }
        .results {
            margin-top: 20px;
            padding: 15px;
            border: 1px solid #ddd;
            border-radius: 5px;
            background: #fafafa;
        }
        .result-section {
            margin-bottom: 20px;
            padding: 10px;
            border-left: 4px solid #007bff;
            background: #f0f7ff;
        }
        .result-section h3 {
            margin-top: 0;
            color: #333;
        }
        .tool-call {
            margin: 10px 0;
            padding: 10px;
            background: #e9ecef;
            border-radius: 3px;
        }
        .success { color: #155724; }
        .error { color: #721c24; }
        pre {
            background: #f8f9fa;
            padding: 10px;
            border-radius: 3px;
            overflow-x: auto;
        }
    </style>
</head>
<body>
    <h1>🤖 Agentic AI Torrent Search</h1>
    
    <div class="request-form">
        <h3>Ask the Agent</h3>
        <p>Enter a request like:</p>
        <ul>
            <li>"Find Ubuntu Linux torrents and save the top one"</li>
            <li>"Search for Debian and check their safety"</li>
            <li>"Find Linux Mint and get details about the first result"</li>
        </ul>
        <input type="text" id="userRequest" placeholder="Enter your request..." />
        <button onclick="executeAgentRequest()">Execute</button>
    </div>

    <div id="results" class="results" style="display: none;">
        <div id="loading">Processing request...</div>
    </div>

    <script>
        async function executeAgentRequest() {
            const requestInput = document.getElementById('userRequest');
            const resultsDiv = document.getElementById('results');
            const loadingDiv = document.getElementById('loading');

            const userRequest = requestInput.value.trim();
            if (!userRequest) {
                alert('Please enter a request');
                return;
            }

            // Clear previous results
            resultsDiv.innerHTML = '';
            resultsDiv.style.display = 'block';

            // Show loading state
            loadingDiv.style.display = 'block';

            try {
                const response = await fetch('/api/agent', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                    },
                    body: JSON.stringify({ request: userRequest })
                });

                const data = await response.json();

                // Hide loading
                loadingDiv.style.display = 'none';

                if (!data.success) {
                    resultsDiv.innerHTML = `
                        <div class="result-section error">
                            <h3>Error</h3>
                            <p>${data.error || 'An error occurred'}</p>
                        </div>
                    `;
                    return;
                }

                // Display results
                let html = '';

                // User request section
                html += `
                    <div class="result-section">
                        <h3>User Request</h3>
                        <p><strong>${data.userRequest}</strong></p>
                    </div>
                `;

                // Final response
                if (data.finalResponse) {
                    html += `
                        <div class="result-section success">
                            <h3>Final Response</h3>
                            <p>${data.finalResponse}</p>
                        </div>
                    `;
                }

                // Actions taken
                html += `<div class="result-section"><h3>Actions Taken</h3>`;
                if (data.actions && data.actions.length > 0) {
                    data.actions.forEach((action, index) => {
                        const actionResult = data.actionResults[index];
                        const status = actionResult.success ? '✓' : '✗';
                        const statusClass = actionResult.success ? 'success' : 'error';
                        
                        html += `
                            <div class="tool-call">
                                <strong>Step ${index + 1}: ${action.tool} ${status}</strong><br/>
                                Input: ${JSON.stringify(action.input, null, 2)}<br/>
                                ${actionResult.result ? `Result: ${actionResult.result}` : ''}
                            </div>
                        `;
                    });
                } else {
                    html += '<p>No actions taken</p>';
                }
                html += '</div>';

                resultsDiv.innerHTML = html;

            } catch (error) {
                loadingDiv.style.display = 'none';
                resultsDiv.innerHTML = `
                    <div class="result-section error">
                        <h3>Error</h3>
                        <p>Failed to execute request: ${error.message}</p>
                        <p><em>Note: The agent requires backend API endpoints to be running.</em></p>
                    </div>
                `;
            }
        }
    </script>
</body>
</html>
