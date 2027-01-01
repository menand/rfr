import {Box, Container, Tab, Tabs, Typography} from "@mui/material"
import {SyntheticEvent, useState} from "react";
import {TabPanel} from "../../components/TabPanel";
import {AllTable} from "../../components/PeopleTable/AllTable";
import {InvitationsTable} from "../../components/PeopleTable/InvitationsTable";
import {OutcomeInvitationsTable} from "../../components/PeopleTable/OutcomeInvitationsTable";
import {FriendsTable} from "../../components/PeopleTable/FriendsTable";

export const PeoplePage = () => {

    const [tabValue, setTabValue] = useState("friends");
    const handleChangeTab = (_event: SyntheticEvent<Element, Event>, value: string) => {
        setTabValue(value);
    }

    const resolveTab = () => {
        switch (tabValue) {
            case "all":
                return (
                    <TabPanel value="all">
                        <AllTable/>
                    </TabPanel>
                );
            case "income":
                return (
                    <TabPanel value="income">
                        <InvitationsTable/>
                    </TabPanel>
                );
            case "outcome":
                return (
                    <TabPanel value="outcome">
                        <OutcomeInvitationsTable/>
                    </TabPanel>
                );
            case "friends":
                return (
                    <TabPanel value="friends">
                        <FriendsTable/>
                    </TabPanel>
                );
        }
    }

    return (
        <Container maxWidth="lg" sx={{pb: 6}}>
            <Typography variant="h4" component="h2" sx={{mb: 2}}>
                People
            </Typography>
            <Box sx={{width: '100%', borderBottom: 1, borderColor: "divider", mb: 3}}>
                <Tabs
                    value={tabValue}
                    onChange={handleChangeTab}
                    aria-label="People tabs"
                    variant="scrollable"
                    allowScrollButtonsMobile
                >
                    <Tab id="simple-tab-friends" label="Friends" value="friends"/>
                    <Tab id="simple-tab-all" label="All People" value="all"/>
                    <Tab id="simple-tab-outcome" label="Outcome invitations" value="outcome"/>
                    <Tab id="simple-tab-income" label="Income invitations" value="income"/>
                </Tabs>
            </Box>
            {
                resolveTab()
            }
        </Container>
    )
}
