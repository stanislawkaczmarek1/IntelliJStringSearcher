package com.example.stringsearcherintellijplugin


import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onCompletion
import searchForTextOccurrences
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.nio.file.Paths
import javax.swing.*

class StringSearchPanel : JPanel(BorderLayout()) {
    private val directoryField = JTextField(30)
    private val searchField = JTextField(30)
    private val startButton = JButton("Start search")
    private val cancelButton = JButton("Cancel search")
    private val resultsArea = JTextArea()

    private var resultsCounter = 0

    private var searchJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    init {
        setupUI()
        setupListeners()
        updateButtonStates(false)
    }

    private fun setupUI() {
        val topPanel = JPanel(GridBagLayout())
        val gbc = GridBagConstraints().apply {
            insets = JBUI.insets(5)
            fill = GridBagConstraints.HORIZONTAL
        }

        gbc.gridx = 0
        gbc.gridy = 0
        gbc.weightx = 0.0
        topPanel.add(JLabel("Directory:"), gbc)

        gbc.gridx = 1
        gbc.weightx = 1.0
        topPanel.add(directoryField, gbc)

        gbc.gridx = 0
        gbc.gridy = 1
        gbc.weightx = 0.0
        topPanel.add(JLabel("Search string:"), gbc)

        gbc.gridx = 1
        gbc.weightx = 1.0
        topPanel.add(searchField, gbc)

        gbc.gridx = 0
        gbc.gridy = 2
        gbc.gridwidth = 2
        val buttonPanel = JPanel()
        buttonPanel.add(startButton)
        buttonPanel.add(cancelButton)
        topPanel.add(buttonPanel, gbc)

        add(topPanel, BorderLayout.NORTH)

        resultsArea.isEditable = false
        val scrollPane = JBScrollPane(resultsArea)
        add(scrollPane, BorderLayout.CENTER)
    }

    private fun setupListeners() {
        startButton.addActionListener {
            startSearch()
        }

        cancelButton.addActionListener {
            cancelSearch()
        }
    }

    private fun startSearch() {
        val directory = directoryField.text.trim()
        val searchString = searchField.text

        if (directory.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please provide a directory path", "Error", JOptionPane.ERROR_MESSAGE)
            return
        }

        if (searchString.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please provide a search string", "Error", JOptionPane.ERROR_MESSAGE)
            return
        }

        resultsArea.text = ""

        val time = java.time.LocalTime.now().withNano(0)
        resultsArea.append("--- New search at $time ---\n\n")

        resultsCounter = 0

        updateButtonStates(true)

        searchJob = scope.launch {
            try {
                val directoryPath = Paths.get(directory)

                searchForTextOccurrences(searchString, directoryPath)
                    .catch { exception ->

                    }
                    .onCompletion {
                        withContext(Dispatchers.Main) {
                            if (resultsCounter == 0) {
                                resultsArea.append("\n--- No occurrences found ---\n")
                            } else {
                                resultsArea.append("\n--- Search completed ---\n")
                            }
                        }
                    }
                    .collect { occurrence ->
                        val relativePath = try {
                            directoryPath.relativize(occurrence.file).toString()
                        } catch (e: Exception) {
                            occurrence.file.toString()
                        }

                        val result = "$relativePath: ${occurrence.line}:${occurrence.offset}\n"

                        withContext(Dispatchers.Main) {
                            resultsArea.append(result)
                            resultsCounter++
                            resultsArea.caretPosition = resultsArea.document.length
                        }
                    }
            } catch (e: CancellationException) {
                withContext(Dispatchers.Main) {
                    resultsArea.append("\n--- Search cancelled ---\n")
                }
            } finally {
                withContext(Dispatchers.Main) {
                    updateButtonStates(false)
                }
            }
        }
    }

    private fun cancelSearch() {
        searchJob?.cancel()
        searchJob = null
    }

    private fun updateButtonStates(searching: Boolean) {
        startButton.isEnabled = !searching
        cancelButton.isEnabled = searching
        directoryField.isEnabled = !searching
        searchField.isEnabled = !searching
    }
}